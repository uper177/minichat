package com.example.minichat.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @Column(unique = true, nullable = false, length = 50)
    private String username;
    
    @Column(nullable = false, length = 255)
    private String password;
    
    @Column(length = 50)
    private String salt;
    
    @Column(length = 50)
    private String ipAddress;
    
    @Column(name = "session_id", length = 100)
    private String sessionId;
    
    @Column(name = "login_time")
    private LocalDateTime loginTime;
    
    @Column(name = "is_admin")
    private boolean admin;
    
    @Column(name = "is_online")
    private boolean online;
    
    @Column(name = "is_banned")
    private boolean banned;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
