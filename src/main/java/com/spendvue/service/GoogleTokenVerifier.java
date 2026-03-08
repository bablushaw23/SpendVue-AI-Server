package com.spendvue.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.spendvue.dto.AuthError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.List;

@Service
public class GoogleTokenVerifier {
    
    private static final Logger log = LoggerFactory.getLogger(GoogleTokenVerifier.class);
    
    @Value("#{'${app.google.client-ids}'.split(',')}")
    private List<String> googleClientIds;
    
    private GoogleIdTokenVerifier verifier;
    
    private GoogleIdTokenVerifier getVerifier() {
        if (verifier == null) {
            verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance()
            )
            .setAudience(googleClientIds)
            .build();
        }
        return verifier;
    }
    
    public GoogleTokenInfo verifyIdToken(String idToken) throws AuthException {
        if (idToken == null || idToken.trim().isEmpty()) {
            throw new AuthException(AuthError.MISSING_TOKEN);
        }
        
        try {
            GoogleIdToken googleIdToken = getVerifier().verify(idToken);
            if (googleIdToken == null) {
                log.debug("Google token verification returned null");
                throw new AuthException(AuthError.INVALID_TOKEN);
            }
            
            GoogleIdToken.Payload payload = googleIdToken.getPayload();
            
            // Verify the token is not expired
            long currentTimeMillis = System.currentTimeMillis();
            long expiryTimeMillis = payload.getExpirationTimeSeconds() * 1000;
            if (expiryTimeMillis < currentTimeMillis) {
                log.debug("Token expired: expiry={}, current={}", expiryTimeMillis, currentTimeMillis);
                throw new AuthException(AuthError.TOKEN_EXPIRED);
            }
            
            // Verify audience or authorized party matches one of our client IDs
            if (!isValidTokenPayload(payload)) {
                Object audience = payload.getAudience();
                Object azp = payload.get("azp");
                log.debug("Invalid token: aud={}, azp={}, expected one of: {}", audience, azp, googleClientIds);
                throw new AuthException(AuthError.UNAUTHORIZED_CLIENT);
            }
            
            log.debug("Token validated for subject: {}, email: {}", payload.getSubject(), payload.getEmail());
            return new GoogleTokenInfo(
                payload.getSubject(),
                payload.getEmail(),
                (String) payload.get("name"),
                (String) payload.get("picture")
            );
            
        } catch (GeneralSecurityException | IOException e) {
            log.debug("Token verification failed with security/IO error", e);
            throw new AuthException(AuthError.INVALID_TOKEN);
        } catch (Exception e) {
            if (e instanceof AuthException) {
                throw e;
            }
            log.debug("Token verification failed with unexpected error", e);
            throw new AuthException(AuthError.INVALID_TOKEN);
        }
    }
    
    private boolean isValidAudience(Object audience) {
        if (audience == null) {
            return false;
        }
        
        // Handle String audience
        if (audience instanceof String) {
            return googleClientIds.contains(audience);
        }
        
        // Handle List audience
        if (audience instanceof List) {
            for (Object item : (List<?>) audience) {
                if (item instanceof String && googleClientIds.contains(item)) {
                    return true;
                }
            }
            return false;
        }
        
        // Check authorized party (azp) as fallback
        // Note: We'll check azp separately if needed
        return false;
    }
    
    private boolean isValidTokenPayload(GoogleIdToken.Payload payload) {
        // Check audience
        Object audience = payload.getAudience();
        if (isValidAudience(audience)) {
            return true;
        }
        
        // Check authorized party (azp)
        Object azp = payload.get("azp");
        if (azp instanceof String && googleClientIds.contains(azp)) {
            return true;
        }
        
        return false;
    }
    
    public static class GoogleTokenInfo {
        private final String sub;
        private final String email;
        private final String name;
        private final String picture;
        
        public GoogleTokenInfo(String sub, String email, String name, String picture) {
            this.sub = sub;
            this.email = email;
            this.name = name;
            this.picture = picture;
        }
        
        public String getSub() {
            return sub;
        }
        
        public String getEmail() {
            return email;
        }
        
        public String getName() {
            return name;
        }
        
        public String getPicture() {
            return picture;
        }
    }
    
    public static class AuthException extends RuntimeException {
        private final AuthError authError;
        
        public AuthException(AuthError authError) {
            super(authError.getMessage());
            this.authError = authError;
        }
        
        public AuthError getAuthError() {
            return authError;
        }
    }
}