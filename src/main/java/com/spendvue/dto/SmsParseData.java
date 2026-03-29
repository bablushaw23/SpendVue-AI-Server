package com.spendvue.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SmsParseData {
    
    private Double amount;
    private String merchant;
    private String last4Digits;
    private String transactionType; // DEBIT or CREDIT
    private String category;
    private String confidence; // HIGH, MEDIUM, LOW
    
    public SmsParseData() {
    }
    
    public SmsParseData(Double amount, String merchant, String last4Digits, String transactionType, String category, String confidence) {
        this.amount = amount;
        this.merchant = merchant;
        this.last4Digits = last4Digits;
        this.transactionType = transactionType;
        this.category = category;
        this.confidence = confidence;
    }
    
    public Double getAmount() {
        return amount;
    }
    
    public void setAmount(Double amount) {
        this.amount = amount;
    }
    
    public String getMerchant() {
        return merchant;
    }
    
    public void setMerchant(String merchant) {
        this.merchant = merchant;
    }
    
    public String getLast4Digits() {
        return last4Digits;
    }
    
    public void setLast4Digits(String last4Digits) {
        this.last4Digits = last4Digits;
    }
    
    public String getTransactionType() {
        return transactionType;
    }
    
    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }
    
    public String getCategory() {
        return category;
    }
    
    public void setCategory(String category) {
        this.category = category;
    }
    
    public String getConfidence() {
        return confidence;
    }
    
    public void setConfidence(String confidence) {
        this.confidence = confidence;
    }
}