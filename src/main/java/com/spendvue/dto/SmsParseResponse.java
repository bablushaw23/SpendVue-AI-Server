package com.spendvue.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SmsParseResponse {
    
    @JsonProperty("success")
    private boolean success;
    
    @JsonProperty("data")
    private SmsParseData data;
    
    @JsonProperty("error")
    private String error;
    
    @JsonProperty("error_code")
    private String errorCode;
    
    public SmsParseResponse() {
    }
    
    public static SmsParseResponse success(SmsParseData data) {
        SmsParseResponse response = new SmsParseResponse();
        response.success = true;
        response.data = data;
        return response;
    }
    
    public static SmsParseResponse error(String error, String errorCode) {
        SmsParseResponse response = new SmsParseResponse();
        response.success = false;
        response.error = error;
        response.errorCode = errorCode;
        return response;
    }
    
    public boolean isSuccess() {
        return success;
    }
    
    public void setSuccess(boolean success) {
        this.success = success;
    }
    
    public SmsParseData getData() {
        return data;
    }
    
    public void setData(SmsParseData data) {
        this.data = data;
    }
    
    public String getError() {
        return error;
    }
    
    public void setError(String error) {
        this.error = error;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
    
    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }
}