package com.spendvue.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum AuthError {
    
    INVALID_TOKEN(401, "Invalid Google token"),
    TOKEN_EXPIRED(401, "Google token expired"),
    MISSING_TOKEN(400, "ID token is required"),
    UNAUTHORIZED_CLIENT(401, "Unauthorized client"),
    USER_CREATION_FAILED(500, "Failed to create user"),
    INTERNAL_ERROR(500, "Internal server error");
    
    private final int statusCode;
    private final String message;
    
    AuthError(int statusCode, String message) {
        this.statusCode = statusCode;
        this.message = message;
    }
    
    public int getStatusCode() {
        return statusCode;
    }
    
    public String getMessage() {
        return message;
    }
    
    public ErrorResponse toResponse() {
        return new ErrorResponse(this.name(), this.message);
    }
    
    public static class ErrorResponse {
        
        @JsonProperty("error_code")
        private String errorCode;
        
        @JsonProperty("message")
        private String message;
        
        public ErrorResponse() {
        }
        
        public ErrorResponse(String errorCode, String message) {
            this.errorCode = errorCode;
            this.message = message;
        }
        
        public String getErrorCode() {
            return errorCode;
        }
        
        public void setErrorCode(String errorCode) {
            this.errorCode = errorCode;
        }
        
        public String getMessage() {
            return message;
        }
        
        public void setMessage(String message) {
            this.message = message;
        }
    }
}