package com.stapta.salesorder.dto;

import java.time.OffsetDateTime;
import java.util.List;

public class AgenticOrderResponse {

    private Long orderId;
    private String customerName;
    private String location;
    private String deliveryAddress;   // ✅ added
    private String deliveryDate;      // ✅ added
    private String status;
    private OffsetDateTime createdAt; // ✅ added
    private List<ItemDecision> items;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }

    public String getDeliveryDate() { return deliveryDate; }
    public void setDeliveryDate(String deliveryDate) { this.deliveryDate = deliveryDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public List<ItemDecision> getItems() { return items; }
    public void setItems(List<ItemDecision> items) { this.items = items; }

    public static class ItemDecision {

        private String extractedName;
        private Integer quantity;
        private String unit;
        private Long matchedProductId;
        private String matchedProductName;
        private Integer confidence;

        public String getExtractedName() { return extractedName; }
        public void setExtractedName(String e) { this.extractedName = e; }

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer q) { this.quantity = q; }

        public String getUnit() { return unit; }
        public void setUnit(String u) { this.unit = u; }

        public Long getMatchedProductId() { return matchedProductId; }
        public void setMatchedProductId(Long id) { this.matchedProductId = id; }

        public String getMatchedProductName() { return matchedProductName; }
        public void setMatchedProductName(String n) { this.matchedProductName = n; }

        public Integer getConfidence() { return confidence; }
        public void setConfidence(Integer c) { this.confidence = c; }
    }
}