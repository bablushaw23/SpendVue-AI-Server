package com.spendvue.service;

import com.spendvue.dto.LoginResponse;
import com.spendvue.entity.User;
import com.spendvue.repository.UserRepository;
import com.spendvue.service.GoogleTokenVerifier.AuthException;
import com.spendvue.service.GoogleTokenVerifier.GoogleTokenInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    
    private final GoogleTokenVerifier googleTokenVerifier;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    
    public AuthService(GoogleTokenVerifier googleTokenVerifier, 
                      JwtService jwtService, 
                      UserRepository userRepository) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }
    
    @Transactional
    public LoginResponse authenticateWithGoogle(String idToken) {
        // 1. Verify Google ID token
        GoogleTokenInfo tokenInfo;
        try {
            tokenInfo = googleTokenVerifier.verifyIdToken(idToken);
        } catch (AuthException e) {
            throw e; // Re-throw for controller to handle
        }
        
        // 2. Find or create user
        User user = userRepository.findByGoogleSub(tokenInfo.getSub())
                .orElseGet(() -> createNewUser(tokenInfo));
        
        // 3. Update last login
        user.updateLastLogin();
        userRepository.save(user);
        
        // 4. Generate JWT
        String jwt = jwtService.generateToken(user);
        
        // 5. Return response
        return new LoginResponse(
            jwt,
            user.getId().toString(),
            user.getEmail(),
            user.getName()
        );
    }
    
    private User createNewUser(GoogleTokenInfo tokenInfo) {
        try {
            User newUser = new User(
                tokenInfo.getSub(),
                tokenInfo.getEmail(),
                tokenInfo.getName()
            );
            return userRepository.save(newUser);
        } catch (Exception e) {
            throw new AuthException(com.spendvue.dto.AuthError.USER_CREATION_FAILED);
        }
    }
    
    @Transactional
    public LoginResponse authenticateDummy(String displayName, String email) {
        // Generate a deterministic google sub from email (for dummy users)
        String dummySub = "dummy|" + email.hashCode();
        
        User user = userRepository.findByGoogleSub(dummySub)
                .orElseGet(() -> {
                    User newUser = new User(dummySub, email, displayName);
                    return userRepository.save(newUser);
                });
        
        user.updateLastLogin();
        userRepository.save(user);
        
        String jwt = jwtService.generateToken(user);
        return new LoginResponse(
            jwt,
            user.getId().toString(),
            user.getEmail(),
            user.getName()
        );
    }
}