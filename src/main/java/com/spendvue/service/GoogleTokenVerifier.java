package com.spendvue.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.spendvue.dto.AuthError;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.List;

@Service
public class GoogleTokenVerifier {
    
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
                throw new AuthException(AuthError.INVALID_TOKEN);
            }
            
            GoogleIdToken.Payload payload = googleIdToken.getPayload();
            
            // Verify the token is not expired
            long currentTimeMillis = System.currentTimeMillis();
            long expiryTimeMillis = payload.getExpirationTimeSeconds() * 1000;
            if (expiryTimeMillis < currentTimeMillis) {
                throw new AuthException(AuthError.TOKEN_EXPIRED);
            }
            
            // Verify audience matches one of our client IDs
            if (!googleClientIds.contains(payload.getAudience())) {
                throw new AuthException(AuthError.UNAUTHORIZED_CLIENT);
            }
            
            return new GoogleTokenInfo(
                payload.getSubject(),
                payload.getEmail(),
                (String) payload.get("name"),
                (String) payload.get("picture")
            );
            
        } catch (GeneralSecurityException | IOException e) {
            throw new AuthException(AuthError.INVALID_TOKEN);
        } catch (Exception e) {
            if (e instanceof AuthException) {
                throw e;
            }
            throw new AuthException(AuthError.INVALID_TOKEN);
        }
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