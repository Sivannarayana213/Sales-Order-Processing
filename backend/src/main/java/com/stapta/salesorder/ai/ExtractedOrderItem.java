package com.stapta.salesorder.ai;

public class ExtractedOrderItem {

    private String name;
    private Integer quantity;
    private String unit;
    private String itemStatus; // "CLEAR" or "AMBIGUOUS"
    private String suggestedInterpretation; // "Possibly Parle-G based on order history"


    
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getItemStatus() {
        return itemStatus;
    }

    public void setItemStatus(String itemStatus) {
        this.itemStatus = itemStatus;
    }

    public String getSuggestedInterpretation() {
        return suggestedInterpretation;
    }

    public void setSuggestedInterpretation(String suggestedInterpretation) {
        this.suggestedInterpretation = suggestedInterpretation;
    }
}
