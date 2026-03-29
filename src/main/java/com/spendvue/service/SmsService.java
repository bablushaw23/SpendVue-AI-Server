package com.spendvue.service;

import com.spendvue.dto.SmsParseData;
import com.spendvue.dto.SmsParseRequest;
import com.spendvue.dto.SmsParseResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Service
public class SmsService {
    
    private static final Logger log = LoggerFactory.getLogger(SmsService.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    private final WebClient webClient;
    private final String claudeApiKey;
    private final String claudeApiUrl;
    private final String claudeModel;
    private final int maxTokens;
    
    public SmsService(
            @Value("${app.claude.api-key}") String claudeApiKey,
            @Value("${app.claude.api-url}") String claudeApiUrl,
            @Value("${app.claude.model}") String claudeModel,
            @Value("${app.claude.max-tokens}") int maxTokens) {
        this.claudeApiKey = claudeApiKey;
        this.claudeApiUrl = claudeApiUrl;
        this.claudeModel = claudeModel;
        this.maxTokens = maxTokens;
        
        this.webClient = WebClient.builder()
                .baseUrl(claudeApiUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("x-api-key", claudeApiKey)
                .defaultHeader("anthropic-version", "2023-06-01")
                .build();
    }
    
    public SmsParseResponse parseSms(SmsParseRequest request, String userId) {
        log.info("Parsing SMS for user {}: {}", userId, request.getSmsText().substring(0, Math.min(50, request.getSmsText().length())) + "...");
        
        if (claudeApiKey == null || claudeApiKey.isBlank()) {
            log.warn("Claude API key not configured, using mock parsing");
            return mockParseSms(request);
        }
        
        try {
            ClaudeResponse claudeResponse = callClaudeApi(request.getSmsText());
            SmsParseData data = extractDataFromClaudeResponse(claudeResponse);
            return SmsParseResponse.success(data);
        } catch (WebClientResponseException e) {
            log.error("Claude API error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString(), e);
            return SmsParseResponse.error("Claude API error: " + e.getStatusCode(), "CLAUDE_API_ERROR");
        } catch (Exception e) {
            log.error("Error parsing SMS with Claude", e);
            return SmsParseResponse.error("Failed to parse SMS", "PARSING_ERROR");
        }
    }
    
    private ClaudeResponse callClaudeApi(String smsText) {
        String systemPrompt = "You are an expert at parsing Indian bank SMS to extract transaction details. Extract:\n" +
                "- amount (number)\n" +
                "- merchant (string or null)\n" +
                "- last_4_digits of account/card (string)\n" +
                "- transaction_type (DEBIT or CREDIT)\n" +
                "- category (best guess from: Dining, Fuel, Shopping, Groceries, Entertainment, Bills, Healthcare, Emotional)\n" +
                "- confidence (HIGH, MEDIUM, LOW)\n" +
                "\n" +
                "Return JSON only, no explanation.";
        
        ClaudeRequest claudeRequest = new ClaudeRequest(
                claudeModel,
                maxTokens,
                List.of(new Message("user", "Parse this SMS: " + smsText)),
                systemPrompt
        );
        
        return webClient.post()
                .body(Mono.just(claudeRequest), ClaudeRequest.class)
                .retrieve()
                .bodyToMono(ClaudeResponse.class)
                .timeout(Duration.ofSeconds(30))
                .block();
    }
    
    private SmsParseData extractDataFromClaudeResponse(ClaudeResponse response) throws JsonProcessingException {
        String content = response.content().get(0).text();
        JsonNode jsonNode = objectMapper.readTree(content);
        
        SmsParseData data = new SmsParseData();
        data.setAmount(jsonNode.has("amount") ? jsonNode.get("amount").asDouble() : null);
        data.setMerchant(jsonNode.has("merchant") && !jsonNode.get("merchant").isNull() ? jsonNode.get("merchant").asText() : null);
        data.setLast4Digits(jsonNode.has("last_4_digits") ? jsonNode.get("last_4_digits").asText() : null);
        data.setTransactionType(jsonNode.has("transaction_type") ? jsonNode.get("transaction_type").asText() : null);
        data.setCategory(jsonNode.has("category") && !jsonNode.get("category").isNull() ? jsonNode.get("category").asText() : null);
        data.setConfidence(jsonNode.has("confidence") ? jsonNode.get("confidence").asText() : null);
        
        return data;
    }
    
    private SmsParseResponse mockParseSms(SmsParseRequest request) {
        String sms = request.getSmsText().toLowerCase();
        SmsParseData data = new SmsParseData();
        
        if (sms.contains("debited")) {
            data.setTransactionType("DEBIT");
            data.setAmount(extractAmount(sms));
            data.setLast4Digits(extractLast4Digits(sms));
            data.setMerchant(extractMerchant(sms));
            data.setCategory(guessCategory(sms));
            data.setConfidence("MEDIUM");
        } else if (sms.contains("credited")) {
            data.setTransactionType("CREDIT");
            data.setAmount(extractAmount(sms));
            data.setLast4Digits(extractLast4Digits(sms));
            data.setMerchant(null);
            data.setCategory("Income");
            data.setConfidence("MEDIUM");
        } else {
            data.setTransactionType("DEBIT");
            data.setAmount(100.0);
            data.setLast4Digits("0000");
            data.setMerchant("Unknown");
            data.setCategory("Other");
            data.setConfidence("LOW");
        }
        
        return SmsParseResponse.success(data);
    }
    
    private Double extractAmount(String sms) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:rs\\.?|inr)\\s*([0-9,.]+)", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(sms);
            if (m.find()) {
                String amountStr = m.group(1).replaceAll(",", "");
                return Double.parseDouble(amountStr);
            }
        } catch (Exception e) {
            log.debug("Failed to extract amount", e);
        }
        return 0.0;
    }
    
    private String extractLast4Digits(String sms) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\*\\*(\\d{4})").matcher(sms);
            if (m.find()) {
                return m.group(1);
            }
        } catch (Exception e) {
            log.debug("Failed to extract last 4 digits", e);
        }
        return "0000";
    }
    
    private String extractMerchant(String sms) {
        String[] keywords = {"starbucks", "swiggy", "zomato", "amazon", "flipkart", "croma", "bigbazaar"};
        for (String kw : keywords) {
            if (sms.contains(kw)) {
                return kw.substring(0, 1).toUpperCase() + kw.substring(1);
            }
        }
        return null;
    }
    
    private String guessCategory(String sms) {
        if (sms.contains("starbucks") || sms.contains("coffee")) return "Dining";
        if (sms.contains("swiggy") || sms.contains("zomato")) return "Dining";
        if (sms.contains("amazon") || sms.contains("flipkart") || sms.contains("croma")) return "Shopping";
        if (sms.contains("petrol") || sms.contains("fuel")) return "Fuel";
        if (sms.contains("bigbazaar") || sms.contains("grocer")) return "Groceries";
        return "Other";
    }
    
    private record ClaudeRequest(String model, int max_tokens, List<Message> messages, String system) {}
    private record Message(String role, String content) {}
    private record ClaudeResponse(String id, String model, List<Content> content, String stop_reason) {}
    private record Content(String type, String text) {}
}