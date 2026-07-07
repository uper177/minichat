package com.example.minichat.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @Column(unique = true, nullable = false)
    private String username;
    
    private String sessionId;
    
    @Column(name = "is_admin")
    private boolean isAdmin;
    
    @Column(name = "is_online")
    private boolean isOnline;
    
    @Column(name = "is_banned")
    private boolean isBanned;
}
