package com.example.minichat.handler;

import com.example.minichat.entity.ChatMessage;
import com.example.minichat.entity.User;
import com.example.minichat.service.MessageService;
import com.example.minichat.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final UserService userService;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    public ChatWebSocketHandler(UserService userService, MessageService messageService, ObjectMapper objectMapper) {
        this.userService = userService;
        this.messageService = messageService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String username = (String) session.getAttributes().get("username");
        if (username != null) {
            sessions.put(username, session);
            broadcastOnlineUsers();
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        ChatMessage chatMessage = objectMapper.readValue(payload, ChatMessage.class);
        String sender = (String) session.getAttributes().get("username");
        chatMessage.setSender(sender);
        chatMessage.setTimestamp(messageService.getCurrentTime());

        switch (chatMessage.getType()) {
            case "private":
                handlePrivateMessage(chatMessage);
                break;
            case "group":
                handleGroupMessage(chatMessage);
                break;
            case "image":
                handleImageMessage(chatMessage);
                break;
            case "history":
                handleHistoryRequest(session, chatMessage);
                break;
            case "kick":
                handleKickUser(session, chatMessage.getContent());
                break;
            case "ban":
                handleBanUser(session, chatMessage.getContent());
                break;
            case "unban":
                handleUnbanUser(session, chatMessage.getContent());
                break;
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String username = (String) session.getAttributes().get("username");
        if (username != null) {
            sessions.remove(username);
            userService.logout(session.getId());
            broadcastOnlineUsers();
        }
    }

    private void handlePrivateMessage(ChatMessage message) throws IOException {
        WebSocketSession receiverSession = sessions.get(message.getReceiver());
        if (receiverSession != null && receiverSession.isOpen()) {
            receiverSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        }
        WebSocketSession senderSession = sessions.get(message.getSender());
        if (senderSession != null && senderSession.isOpen()) {
            senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        }
        messageService.saveMessage(message);
    }

    private void handleGroupMessage(ChatMessage message) throws IOException {
        for (Map.Entry<String, WebSocketSession> entry : sessions.entrySet()) {
            if (entry.getValue().isOpen()) {
                entry.getValue().sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
            }
        }
        messageService.saveGroupMessage(message);
    }

    private void handleImageMessage(ChatMessage message) throws IOException {
        String imagePath = messageService.saveImage(
                java.util.Base64.getDecoder().decode(message.getContent()),
                message.getFileName()
        );
        if (imagePath != null) {
            message.setContent(imagePath);
            handlePrivateMessage(message);
        }
    }

    private void handleHistoryRequest(WebSocketSession session, ChatMessage message) throws IOException {
        String receiver = message.getReceiver();
        String sender = (String) session.getAttributes().get("username");
        var history = messageService.loadMessages(sender, receiver);
        Map<String, Object> response = new HashMap<>();
        response.put("type", "history");
        response.put("receiver", receiver);
        response.put("messages", history);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
    }

    private void handleKickUser(WebSocketSession session, String username) throws IOException {
        User admin = userService.getUserBySessionId(session.getId());
        if (admin != null && admin.isAdmin()) {
            WebSocketSession targetSession = sessions.get(username);
            if (targetSession != null) {
                Map<String, String> response = new HashMap<>();
                response.put("type", "kicked");
                targetSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
                targetSession.close();
            }
            userService.kickUser(username);
            sessions.remove(username);
            broadcastOnlineUsers();
        }
    }

    private void handleBanUser(WebSocketSession session, String username) throws IOException {
        User admin = userService.getUserBySessionId(session.getId());
        if (admin != null && admin.isAdmin()) {
            WebSocketSession targetSession = sessions.get(username);
            if (targetSession != null) {
                Map<String, String> response = new HashMap<>();
                response.put("type", "banned");
                targetSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
                targetSession.close();
            }
            userService.banUser(username);
            sessions.remove(username);
            broadcastOnlineUsers();
        }
    }

    private void handleUnbanUser(WebSocketSession session, String username) throws IOException {
        User admin = userService.getUserBySessionId(session.getId());
        if (admin != null && admin.isAdmin()) {
            userService.unbanUser(username);
            broadcastOnlineUsers();
        }
    }

    private void broadcastOnlineUsers() throws IOException {
        Map<String, Object> response = new HashMap<>();
        response.put("type", "onlineUsers");
        response.put("users", userService.getOnlineUsers());
        response.put("bannedUsers", userService.getBannedUsers());
        String json = objectMapper.writeValueAsString(response);
        for (WebSocketSession s : sessions.values()) {
            if (s.isOpen()) {
                s.sendMessage(new TextMessage(json));
            }
        }
    }
}
