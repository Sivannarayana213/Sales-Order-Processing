package com.stapta.salesorder.ai;

import java.util.ArrayList;
import java.util.List;

public class ExtractedOrderData {

    private boolean validOrder;
    private String customerName;
    private String location;
    private String deliveryAddress;
    private String rejectionReason;
    private String deliveryDate; 
    private List<ExtractedOrderItem> items = new ArrayList<>();
    
    public String getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(String deliveryDate) {
        this.deliveryDate = deliveryDate;
    }
    public boolean isValidOrder() {
        return validOrder;
    }

    public void setValidOrder(boolean validOrder) {
        this.validOrder = validOrder;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public List<ExtractedOrderItem> getItems() {
        return items;
    }

    public void setItems(List<ExtractedOrderItem> items) {
        this.items = items;
    }
}
