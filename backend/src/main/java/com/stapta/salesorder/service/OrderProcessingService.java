package com.stapta.salesorder.service;

import com.stapta.salesorder.ai.ExtractedOrderData;
import com.stapta.salesorder.ai.ExtractedOrderItem;
import com.stapta.salesorder.ai.ProductMatchDecision;
import com.stapta.salesorder.dto.AgenticOrderResponse;
import com.stapta.salesorder.entity.Order;
import com.stapta.salesorder.entity.OrderItem;
import com.stapta.salesorder.entity.Product;
import com.stapta.salesorder.exception.InvalidOrderException;
import com.stapta.salesorder.repository.OrderRepository;
import com.stapta.salesorder.repository.ProductRepository;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderProcessingService {

    private static final Logger log =
            LoggerFactory.getLogger(OrderProcessingService.class);

    private final AiOrderExtractionService aiOrderExtractionService;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ProductMatcherService productMatcherService;
    private final InventoryService inventoryService;

    public OrderProcessingService(
            AiOrderExtractionService aiOrderExtractionService,
            OrderRepository orderRepository,
            ProductRepository productRepository,
            ProductMatcherService productMatcherService,
            InventoryService inventoryService) {
        this.aiOrderExtractionService = aiOrderExtractionService;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.productMatcherService = productMatcherService;
        this.inventoryService = inventoryService;
    }

    // ── Process raw text ───────────────────────────────────────────────────────
    @Transactional
    public AgenticOrderResponse processOrder(String rawText) {
        return processOrder(rawText, null);
    }

    @Transactional
    public AgenticOrderResponse processOrder(String rawText, String senderPhone) {
        if (rawText == null || rawText.isBlank()) {
            throw new InvalidOrderException("Order input is empty");
        }
        ExtractedOrderData extracted = aiOrderExtractionService.extractOrder(rawText);
        return buildAndSave(extracted, senderPhone, rawText);
    }

    // ── Process pre-extracted (PDF / image) ───────────────────────────────────
    @Transactional
    public AgenticOrderResponse processExtractedOrder(
            ExtractedOrderData extracted, String senderPhone) {
        return buildAndSave(extracted, senderPhone, "Uploaded file order");
    }

    // ── Core builder ───────────────────────────────────────────────────────────
    @Transactional
    private AgenticOrderResponse buildAndSave(
            ExtractedOrderData extracted,
            String senderPhone,
            String rawText) {

        // Validate
        if (extracted == null || !extracted.isValidOrder()) {
            String reason = (extracted == null
                    || extracted.getRejectionReason() == null)
                    ? "Input is not a valid order"
                    : extracted.getRejectionReason();
            throw new InvalidOrderException(reason);
        }

        List<ExtractedOrderItem> extractedItems =
                extracted.getItems() == null
                        ? Collections.emptyList()
                        : extracted.getItems();

        if (extractedItems.isEmpty()) {
            throw new InvalidOrderException(
                    "No order items were found in the input");
        }

        // Build Order entity
        Order order = new Order();
        order.setRawText(rawText != null ? rawText : "");
        order.setCustomerName(
                valueOrDefault(extracted.getCustomerName(), "Walk-in Customer"));
        order.setCustomerLocation(
                valueOrDefault(extracted.getLocation(), ""));
        order.setDeliveryAddress(
                valueOrDefault(extracted.getDeliveryAddress(), ""));
        order.setDeliveryDate(extracted.getDeliveryDate());
        order.setCreatedAt(OffsetDateTime.now());
        order.setStatus("NEEDS_REVIEW");

        // Process items
        boolean anyMatched = false;

        for (ExtractedOrderItem extractedItem : extractedItems) {
            if (extractedItem == null) continue;

            String name = valueOrDefault(extractedItem.getName(), "UNKNOWN_ITEM");
            int qty = (extractedItem.getQuantity() == null
                    || extractedItem.getQuantity() <= 0)
                    ? 1 : extractedItem.getQuantity();
            String unit = valueOrDefault(extractedItem.getUnit(), "unit");

            // Match product
            ProductMatchDecision match = productMatcherService.match(name);
            int confidence = (match == null || match.getConfidence() == null)
                    ? 0 : match.getConfidence();
            Long matchedId = (match == null) ? null : match.getMatchedProductId();

            // Look up product name from DB
            String matchedProductName = null;
            if (matchedId != null) {
                matchedProductName = productRepository.findById(matchedId)
                        .map(Product::getName)
                        .orElse(null);
            }

            // Build OrderItem
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setExtractedName(name);
            orderItem.setQuantity(qty);
            orderItem.setUnit(unit);
            orderItem.setMatchedProductId(matchedId);
            orderItem.setMatchedProductName(matchedProductName);
            orderItem.setMatchConfidence(confidence);

            if (matchedId != null && confidence >= 85) {
                anyMatched = true;
            }

            order.getItems().add(orderItem);
        }

        // Set final order status
        order.setStatus(anyMatched ? "MATCHED" : "NEEDS_REVIEW");

        // Save
        Order saved = orderRepository.save(order);
        log.info("Order {} saved — status: {}", saved.getId(), saved.getStatus());

        // Auto-deduct inventory for matched orders
        if ("MATCHED".equals(saved.getStatus())) {
            for (OrderItem item : saved.getItems()) {
                if (item.getMatchedProductId() != null) {
                    String productName = item.getMatchedProductName() != null
                            ? item.getMatchedProductName()
                            : item.getExtractedName();
                    inventoryService.deductStock(
                            productName,
                            item.getQuantity(),
                            saved.getId());
                }
            }
        }

        return toResponse(saved);
    }

    // ── GET all orders ─────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<AgenticOrderResponse> getAllOrders(int page, int size) {
        return orderRepository
                .findAll(PageRequest.of(page, size,
                        Sort.by("createdAt").descending()))
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── GET single order ───────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public AgenticOrderResponse getOrderById(Long id) {
        return orderRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new InvalidOrderException(
                        "Order not found with ID: " + id));
    }

    // ── Update status ──────────────────────────────────────────────────────────
    @Transactional
    public AgenticOrderResponse updateOrderStatus(Long id, String status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new InvalidOrderException(
                        "Order not found with ID: " + id));
        order.setStatus(status);
        Order saved = orderRepository.save(order);
        log.info("Order {} status updated to {}", id, status);
        return toResponse(saved);
    }

    // ── Response mapper ────────────────────────────────────────────────────────
    private AgenticOrderResponse toResponse(Order order) {
        AgenticOrderResponse response = new AgenticOrderResponse();
        response.setOrderId(order.getId());
        response.setCustomerName(order.getCustomerName());
        response.setLocation(order.getCustomerLocation());
        response.setDeliveryAddress(order.getDeliveryAddress());
        response.setDeliveryDate(order.getDeliveryDate());
        response.setStatus(order.getStatus());
        response.setCreatedAt(order.getCreatedAt());

        List<AgenticOrderResponse.ItemDecision> items = order.getItems()
                .stream()
                .map(item -> {
                    AgenticOrderResponse.ItemDecision d =
                            new AgenticOrderResponse.ItemDecision();
                    d.setExtractedName(item.getExtractedName());
                    d.setQuantity(item.getQuantity());
                    d.setUnit(item.getUnit());
                    d.setMatchedProductId(item.getMatchedProductId());
                    d.setMatchedProductName(item.getMatchedProductName());
                    // ✅ FIXED — reads from item not from decision
                    d.setConfidence(item.getMatchConfidence() != null
                            ? item.getMatchConfidence() : 0);
                    return d;
                })
                .collect(Collectors.toList());

        response.setItems(items);
        return response;
    }

    // ── Utility ────────────────────────────────────────────────────────────────
    private String valueOrDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }
}