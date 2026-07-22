package com.stapta.salesorder.service;

import com.stapta.salesorder.dto.AgenticOrderResponse;
import com.stapta.salesorder.dto.AgenticOrderResponse.ItemDecision;
import org.springframework.stereotype.Service;

@Service
public class OrderConfirmationService {

    private final WhatsAppService whatsAppService;

    public OrderConfirmationService(WhatsAppService whatsAppService) {
        this.whatsAppService = whatsAppService;
    }

    public void sendConfirmation(
            String distributorPhone,
            AgenticOrderResponse order) {

        if (distributorPhone == null || distributorPhone.isBlank()) {
            return;
        }

        String message = buildConfirmationMessage(order);
        whatsAppService.sendOrderConfirmation(distributorPhone, message);
    }

    private String buildConfirmationMessage(AgenticOrderResponse order) {
        StringBuilder sb = new StringBuilder();
        sb.append("✅ ORDER CONFIRMED\n\n");
        sb.append("Order ID : #").append(order.getOrderId()).append("\n");

        if (order.getCustomerName() != null
                && !order.getCustomerName().equals("Walk-in Customer")) {
            sb.append("Customer : ").append(order.getCustomerName()).append("\n");
        }

        if (order.getDeliveryDate() != null) {
            sb.append("Delivery : ").append(order.getDeliveryDate()).append("\n");
        }

        sb.append("\nItems ordered:\n");

        int totalItems = 0;
        for (ItemDecision item : order.getItems()) {
            sb.append(String.format("  • %d %s %s",
                    item.getQuantity(),
                    item.getUnit(),
                    item.getExtractedName()));

            // Flag needs review items
            if (item.getConfidence() != null && item.getConfidence() < 85) {
                sb.append(" ⚠️ (under review)");
            }
            sb.append("\n");
            totalItems += item.getQuantity();
        }

        sb.append("\nTotal units : ").append(totalItems).append("\n");
        sb.append("Status      : ").append(order.getStatus()).append("\n\n");
        sb.append("Thank you for your order! 🙏");

        return sb.toString();
    }
}