package com.example.minichat.service;

import com.example.minichat.entity.ChatMessage;
import com.example.minichat.repository.ChatMessageRepository;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class MessageService {

    private static final String IMAGE_DIR = "./chat_images";
    private final ChatMessageRepository messageRepository;

    public MessageService(ChatMessageRepository messageRepository) {
        this.messageRepository = messageRepository;
        try {
            Files.createDirectories(Paths.get(IMAGE_DIR));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void saveMessage(ChatMessage message) {
        messageRepository.save(message);
    }

    public List<ChatMessage> loadPrivateMessages(String user1, String user2) {
        return messageRepository.findPrivateMessages(user1, user2);
    }

    public List<ChatMessage> loadGroupMessages(Long groupId) {
        return messageRepository.findGroupMessages(groupId);
    }

    public List<ChatMessage> getUserMessages(String username) {
        return messageRepository.findUserMessages(username);
    }

    public String saveImage(byte[] imageData, String fileName) {
        String uniqueName = System.currentTimeMillis() + "_" + fileName;
        try {
            Files.write(Paths.get(IMAGE_DIR, uniqueName), imageData);
            return "/images/" + uniqueName;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public byte[] loadImage(String fileName) throws IOException {
        return Files.readAllBytes(Paths.get(IMAGE_DIR, fileName));
    }

    public String getCurrentTime() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
