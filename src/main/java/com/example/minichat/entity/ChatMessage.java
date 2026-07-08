package com.example.minichat.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "chat_messages")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, length = 50)
    private String type;
    
    @Column(length = 50)
    private String sender;
    
    @Column(length = 50)
    private String receiver;
    
    @Column(name = "group_id")
    private Long groupId;
    
    @Column(length = 20)
    private String msgType;
    
    @Column(columnDefinition = "TEXT")
    private String content;
    
    private String timestamp;
    
    private String fileName;
    
    @Column(name = "is_image")
    private boolean image;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
