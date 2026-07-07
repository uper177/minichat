package com.example.minichat.repository;

import com.example.minichat.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    @Query("SELECT m FROM ChatMessage m WHERE (m.sender = :user1 AND m.receiver = :user2) OR (m.sender = :user2 AND m.receiver = :user1) ORDER BY m.createdAt ASC")
    List<ChatMessage> findPrivateMessages(@Param("user1") String user1, @Param("user2") String user2);
    
    @Query("SELECT m FROM ChatMessage m WHERE m.type = 'group' ORDER BY m.createdAt ASC")
    List<ChatMessage> findGroupMessages();
}
