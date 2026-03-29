package com.spendvue.dto;

import jakarta.validation.constraints.NotBlank;

public class SmsParseRequest {
    
    @NotBlank(message = "SMS text cannot be blank")
    private String smsText;
    
    private String sender;
    
    private String timestamp;
    
    public SmsParseRequest() {
    }
    
    public SmsParseRequest(String smsText, String sender, String timestamp) {
        this.smsText = smsText;
        this.sender = sender;
        this.timestamp = timestamp;
    }
    
    public String getSmsText() {
        return smsText;
    }
    
    public void setSmsText(String smsText) {
        this.smsText = smsText;
    }
    
    public String getSender() {
        return sender;
    }
    
    public void setSender(String sender) {
        this.sender = sender;
    }
    
    public String getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}