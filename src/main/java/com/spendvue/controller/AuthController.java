package com.spendvue.controller;

import com.spendvue.dto.AuthError;
import com.spendvue.dto.DummyAuthRequest;
import com.spendvue.dto.GoogleLoginRequest;
import com.spendvue.dto.LoginResponse;
import com.spendvue.service.AuthService;
import com.spendvue.service.GoogleTokenVerifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*") // Allow Android emulator (10.0.2.2)
public class AuthController {
    
    private final AuthService authService;
    
    public AuthController(AuthService authService) {
        this.authService = authService;
    }
    
    @PostMapping("/google")
    public ResponseEntity<?> googleAuth(@Valid @RequestBody GoogleLoginRequest request) {
        try {
            LoginResponse response = authService.authenticateWithGoogle(request.getIdToken());
            return ResponseEntity.ok(response);
        } catch (GoogleTokenVerifier.AuthException e) {
            AuthError.ErrorResponse errorResponse = e.getAuthError().toResponse();
            return ResponseEntity.status(e.getAuthError().getStatusCode()).body(errorResponse);
        } catch (Exception e) {
            AuthError.ErrorResponse errorResponse = AuthError.INTERNAL_ERROR.toResponse();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }
    
    @PostMapping("/google/dummy")
    public ResponseEntity<?> dummyAuth(@Valid @RequestBody DummyAuthRequest request) {
        try {
            LoginResponse response = authService.authenticateDummy(request.getDisplayName(), request.getEmail());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            AuthError.ErrorResponse errorResponse = AuthError.INTERNAL_ERROR.toResponse();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }
    
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("SpendVue Auth Service is running");
    }
}