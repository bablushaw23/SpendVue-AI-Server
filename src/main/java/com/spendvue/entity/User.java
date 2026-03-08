package com.spendvue.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "google_sub", unique = true, nullable = false)
    private String googleSub;  // Google's 'sub' claim
    
    @Column(nullable = false)
    private String email;
    
    private String name;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "last_login")
    private Instant lastLogin;
    
    // Constructors
    public User() {
    }
    
    public User(String googleSub, String email, String name) {
        this.googleSub = googleSub;
        this.email = email;
        this.name = name;
        this.createdAt = Instant.now();
        this.lastLogin = Instant.now();
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getGoogleSub() {
        return googleSub;
    }
    
    public void setGoogleSub(String googleSub) {
        this.googleSub = googleSub;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
    
    public Instant getLastLogin() {
        return lastLogin;
    }
    
    public void setLastLogin(Instant lastLogin) {
        this.lastLogin = lastLogin;
    }
    
    public void updateLastLogin() {
        this.lastLogin = Instant.now();
    }
    
    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", googleSub='" + googleSub + '\'' +
                ", email='" + email + '\'' +
                ", name='" + name + '\'' +
                ", createdAt=" + createdAt +
                ", lastLogin=" + lastLogin +
                '}';
    }
}