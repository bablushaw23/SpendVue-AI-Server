package com.spendvue.controller;

import com.spendvue.dto.SmsParseRequest;
import com.spendvue.dto.SmsParseResponse;
import com.spendvue.service.JwtService;
import com.spendvue.service.SmsService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sms")
@CrossOrigin(origins = "*")
public class SmsController {
    
    private static final Logger log = LoggerFactory.getLogger(SmsController.class);
    
    private final SmsService smsService;
    private final JwtService jwtService;
    
    public SmsController(SmsService smsService, JwtService jwtService) {
        this.smsService = smsService;
        this.jwtService = jwtService;
    }
    
    @PostMapping("/parse")
    public ResponseEntity<SmsParseResponse> parseSms(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody SmsParseRequest request) {
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or invalid Authorization header");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(SmsParseResponse.error("Missing or invalid Authorization header", "UNAUTHORIZED"));
        }
        
        try {
            String token = authHeader.substring(7);
            String userId = jwtService.extractUserId(token);
            log.debug("Parsing SMS for user: {}", userId);
            
            SmsParseResponse response = smsService.parseSms(request, userId);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Error processing SMS parse request", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(SmsParseResponse.error("Internal server error", "INTERNAL_ERROR"));
        }
    }
    
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("SMS parsing service is operational");
    }
}