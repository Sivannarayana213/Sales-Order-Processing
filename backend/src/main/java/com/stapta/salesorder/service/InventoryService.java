package com.stapta.salesorder.service;

import com.stapta.salesorder.entity.InventoryItem;
import com.stapta.salesorder.entity.StockAlert;
import com.stapta.salesorder.entity.StockMovement;
import com.stapta.salesorder.exception.InvalidOrderException;
import com.stapta.salesorder.repository.InventoryItemRepository;
import com.stapta.salesorder.repository.StockAlertRepository;
import com.stapta.salesorder.repository.StockMovementRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryItemRepository inventoryItemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final StockAlertRepository stockAlertRepository;
    private final WhatsAppService whatsAppService;

    public InventoryService(
            InventoryItemRepository inventoryItemRepository,
            StockMovementRepository stockMovementRepository,
            StockAlertRepository stockAlertRepository,
            WhatsAppService whatsAppService) {
        this.inventoryItemRepository = inventoryItemRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.stockAlertRepository = stockAlertRepository;
        this.whatsAppService = whatsAppService;
    }

    // ── Deduct stock when order is confirmed ───────────────────────────────────
    @Transactional
    public void deductStock(String productName, Integer quantity, Long orderId) {
        // Find inventory item by product name
        Optional<InventoryItem> itemOpt = inventoryItemRepository
                .findByProductNameIgnoreCase(productName);

        if (itemOpt.isEmpty()) {
            // Try partial match
            List<InventoryItem> matches = inventoryItemRepository
                    .findByProductNameContainingIgnoreCase(productName);
            if (matches.isEmpty()) {
                log.warn("No inventory item found for product: [{}] — skipping deduction",
                        productName);
                return;
            }
            itemOpt = Optional.of(matches.get(0));
        }

        InventoryItem item = itemOpt.get();
        int stockBefore = item.getCurrentStock();

        // Warn if insufficient stock but still process
        if (item.getCurrentStock() < quantity) {
            log.warn("Insufficient stock for [{}] — requested: {}, available: {}",
                    item.getProductName(), quantity, item.getCurrentStock());
            createAlert(item, "OUT_OF_STOCK");
        }

        // Deduct stock
        int newStock = Math.max(0, item.getCurrentStock() - quantity);
        item.setCurrentStock(newStock);
        item.setLastUpdated(OffsetDateTime.now());
        inventoryItemRepository.save(item);

        // Record movement
        recordMovement(item, "DEDUCTION", quantity, stockBefore, newStock, orderId,
                "Order deduction — order ID: " + orderId);

        log.info("Stock deducted: [{}] {} units. Before: {}, After: {}",
                item.getProductName(), quantity, stockBefore, newStock);

        // Check low stock threshold
        if (item.isLowStock()) {
            log.warn("LOW STOCK ALERT: [{}] current stock: {}, threshold: {}",
                    item.getProductName(), item.getCurrentStock(),
                    item.getReorderThreshold());
            createAlert(item, "LOW_STOCK");
        }
    }

    // ── Manual stock addition (receiving new stock) ────────────────────────────
    @Transactional
    public InventoryItem addStock(String skuId, Integer quantity, String reason) {
        InventoryItem item = inventoryItemRepository.findBySkuId(skuId)
                .orElseThrow(() -> new InvalidOrderException(
                        "Inventory item not found for SKU: " + skuId));

        int stockBefore = item.getCurrentStock();
        item.setCurrentStock(stockBefore + quantity);
        item.setLastUpdated(OffsetDateTime.now());
        inventoryItemRepository.save(item);

        recordMovement(item, "ADDITION", quantity, stockBefore,
                item.getCurrentStock(), null, reason);

        // Resolve any active low stock alerts
        resolveActiveAlert(item);

        log.info("Stock added: [{}] +{} units. New total: {}",
                item.getProductName(), quantity, item.getCurrentStock());
        return item;
    }

    // ── Manual stock adjustment (correction) ──────────────────────────────────
    @Transactional
    public InventoryItem adjustStock(String skuId, Integer newStockLevel, String reason) {
        InventoryItem item = inventoryItemRepository.findBySkuId(skuId)
                .orElseThrow(() -> new InvalidOrderException(
                        "Inventory item not found for SKU: " + skuId));

        int stockBefore = item.getCurrentStock();
        int difference = newStockLevel - stockBefore;

        item.setCurrentStock(newStockLevel);
        item.setLastUpdated(OffsetDateTime.now());
        inventoryItemRepository.save(item);

        recordMovement(item, "ADJUSTMENT", Math.abs(difference),
                stockBefore, newStockLevel, null, reason);

        if (item.isLowStock()) {
            createAlert(item, "LOW_STOCK");
        } else {
            resolveActiveAlert(item);
        }

        return item;
    }

    // ── Get all inventory items ────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<InventoryItem> getAllItems() {
        return inventoryItemRepository.findByActiveTrue();
    }

    // ── Get single item ────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public InventoryItem getItemBySkuId(String skuId) {
        return inventoryItemRepository.findBySkuId(skuId)
                .orElseThrow(() -> new InvalidOrderException(
                        "Inventory item not found for SKU: " + skuId));
    }

    // ── Get all active alerts ──────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<StockAlert> getActiveAlerts() {
        return stockAlertRepository.findByStatusOrderByCreatedAtDesc("ACTIVE");
    }

    // ── Get stock movement history for a SKU ───────────────────────────────────
    @Transactional(readOnly = true)
    public List<StockMovement> getMovementHistory(Long inventoryItemId) {
        return stockMovementRepository
                .findByInventoryItemIdOrderByCreatedAtDesc(inventoryItemId);
    }

    // ── Create new inventory item ──────────────────────────────────────────────
    @Transactional
    public InventoryItem createItem(InventoryItem item) {
        item.setCreatedAt(OffsetDateTime.now());
        item.setLastUpdated(OffsetDateTime.now());
        return inventoryItemRepository.save(item);
    }

    // ── Private helpers ────────────────────────────────────────────────────────
    private void recordMovement(
            InventoryItem item,
            String type,
            Integer quantity,
            Integer before,
            Integer after,
            Long orderId,
            String reason) {
        StockMovement movement = new StockMovement();
        movement.setInventoryItem(item);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setStockBefore(before);
        movement.setStockAfter(after);
        movement.setOrderId(orderId);
        movement.setReason(reason);
        movement.setCreatedAt(OffsetDateTime.now());
        stockMovementRepository.save(movement);
    }

    private void createAlert(InventoryItem item, String alertType) {
        // Only create if no active alert already exists for this item
        boolean alertExists = stockAlertRepository
                .findByInventoryItemIdAndStatus(item.getId(), "ACTIVE")
                .isPresent();

        if (alertExists) return;

        StockAlert alert = new StockAlert();
        alert.setInventoryItem(item);
        alert.setAlertType(alertType);
        alert.setCurrentStock(item.getCurrentStock());
        alert.setThreshold(item.getReorderThreshold());
        alert.setStatus("ACTIVE");
        alert.setCreatedAt(OffsetDateTime.now());
        stockAlertRepository.save(alert);

        log.info("Alert created: type={}, SKU={}, stock={}",
                alertType, item.getSkuId(), item.getCurrentStock());

        whatsAppService.sendLowStockAlert(
            item.getProductName(),
            item.getCurrentStock(),
            item.getReorderThreshold(),
            item.getSkuId()
    );
    }

    private void resolveActiveAlert(InventoryItem item) {
        stockAlertRepository
                .findByInventoryItemIdAndStatus(item.getId(), "ACTIVE")
                .ifPresent(alert -> {
                    alert.setStatus("RESOLVED");
                    alert.setResolvedAt(OffsetDateTime.now());
                    stockAlertRepository.save(alert);
                    log.info("Alert resolved for SKU: {}", item.getSkuId());
                });
    }
}
