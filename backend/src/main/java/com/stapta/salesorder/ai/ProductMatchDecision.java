package com.stapta.salesorder.ai;

public class ProductMatchDecision {

    private Long matchedProductId;
    private String matchedProductName;
    private Integer confidence;
    private String reason;

    public Long getMatchedProductId() {
        return matchedProductId;
    }

    public void setMatchedProductId(Long matchedProductId) {
        this.matchedProductId = matchedProductId;
    }

    public String getMatchedProductName() {
        return matchedProductName;
    }

    public void setMatchedProductName(String matchedProductName) {
        this.matchedProductName = matchedProductName;
    }

    public Integer getConfidence() {
        return confidence;
    }

    public void setConfidence(Integer confidence) {
        this.confidence = confidence;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
