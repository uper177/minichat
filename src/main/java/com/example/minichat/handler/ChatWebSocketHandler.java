package com.example.minichat.handler;

import com.example.minichat.entity.ChatMessage;
import com.example.minichat.entity.User;
import com.example.minichat.service.GroupService;
import com.example.minichat.service.MessageService;
import com.example.minichat.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final Map<String, WebSocketSession> sessions = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Long> lastHeartbeat = new java.util.concurrent.ConcurrentHashMap<>();
    private final UserService userService;
    private final GroupService groupService;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;
    private final ExecutorService groupExecutor = Executors.newFixedThreadPool(10);

    public ChatWebSocketHandler(UserService userService, GroupService groupService, 
                                MessageService messageService, ObjectMapper objectMapper) {
        this.userService = userService;
        this.groupService = groupService;
        this.messageService = messageService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String username = (String) session.getAttributes().get("username");
        if (username != null) {
            sessions.put(username, session);
            lastHeartbeat.put(username, System.currentTimeMillis());
            broadcastOnlineUsers();
            sendUserGroups(username);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        Map<String, Object> data = objectMapper.readValue(payload, Map.class);
        String type = (String) data.get("type");
        String username = (String) session.getAttributes().get("username");
        
        if ("HEARTBEAT".equals(type)) {
            lastHeartbeat.put(username, System.currentTimeMillis());
            return;
        }

        switch (type) {
            case "PRIVATE_MSG":
                handlePrivateMessage(username, data);
                break;
            case "GROUP_MSG":
                handleGroupMessage(username, data);
                break;
            case "CREATE_GROUP":
                handleCreateGroup(session, username, data);
                break;
            case "JOIN_GROUP":
                handleJoinGroup(session, username, data);
                break;
            case "LEAVE_GROUP":
                handleLeaveGroup(session, username, data);
                break;
            case "SEARCH_GROUP":
                handleSearchGroup(session, data);
                break;
            case "LOAD_HISTORY":
                handleLoadHistory(session, username, data);
                break;
            case "ADMIN_KICK":
                handleAdminKick(session, username, data);
                break;
            case "ADMIN_BAN":
                handleAdminBan(session, username, data);
                break;
            case "ADMIN_UNBAN":
                handleAdminUnban(session, username, data);
                break;
            case "ADMIN_BROADCAST":
                handleAdminBroadcast(session, username, data);
                break;
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String username = (String) session.getAttributes().get("username");
        if (username != null) {
            sessions.remove(username);
            lastHeartbeat.remove(username);
            userService.logout(session.getId());
            broadcastOnlineUsers();
        }
    }

    @Scheduled(fixedDelay = 30000)
    public void checkHeartbeat() {
        long now = System.currentTimeMillis();
        List<String> timeoutUsers = lastHeartbeat.entrySet().stream()
                .filter(e -> now - e.getValue() > 60000)
                .map(Map.Entry::getKey)
                .toList();
        
        for (String username : timeoutUsers) {
            WebSocketSession session = sessions.get(username);
            if (session != null && session.isOpen()) {
                try {
                    session.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            sessions.remove(username);
            lastHeartbeat.remove(username);
            userService.logout(username);
        }
        try {
            broadcastOnlineUsers();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void handlePrivateMessage(String sender, Map<String, Object> data) throws IOException {
        String receiver = (String) data.get("to");
        String content = (String) data.get("content");
        String msgType = (String) data.get("msgType");
        boolean isImage = Boolean.TRUE.equals(data.get("isImage"));
        String fileName = (String) data.get("fileName");

        String imagePath = content;
        if (isImage) {
            imagePath = messageService.saveImage(java.util.Base64.getDecoder().decode(content), fileName);
        }

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setType("PRIVATE_MSG");
        chatMessage.setSender(sender);
        chatMessage.setReceiver(receiver);
        chatMessage.setContent(imagePath);
        chatMessage.setMsgType(msgType);
        chatMessage.setImage(isImage);
        chatMessage.setFileName(fileName);
        chatMessage.setTimestamp(messageService.getCurrentTime());
        messageService.saveMessage(chatMessage);

        WebSocketSession receiverSession = sessions.get(receiver);
        if (receiverSession != null && receiverSession.isOpen()) {
            receiverSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(chatMessage)));
        }

        WebSocketSession senderSession = sessions.get(sender);
        if (senderSession != null && senderSession.isOpen()) {
            senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(chatMessage)));
        }
    }

    private void handleGroupMessage(String sender, Map<String, Object> data) throws IOException {
        Long groupId = ((Number) data.get("groupId")).longValue();
        String content = (String) data.get("content");
        String msgType = (String) data.get("msgType");
        boolean isImage = Boolean.TRUE.equals(data.get("isImage"));
        String fileName = (String) data.get("fileName");

        if (!groupService.isMember(groupId, sender)) {
            return;
        }

        String imagePath = content;
        if (isImage) {
            imagePath = messageService.saveImage(java.util.Base64.getDecoder().decode(content), fileName);
        }

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setType("GROUP_MSG");
        chatMessage.setSender(sender);
        chatMessage.setGroupId(groupId);
        chatMessage.setContent(imagePath);
        chatMessage.setMsgType(msgType);
        chatMessage.setImage(isImage);
        chatMessage.setFileName(fileName);
        chatMessage.setTimestamp(messageService.getCurrentTime());
        messageService.saveMessage(chatMessage);

        List<String> members = groupService.getGroupMembers(groupId);
        for (String member : members) {
            WebSocketSession memberSession = sessions.get(member);
            if (memberSession != null && memberSession.isOpen()) {
                final WebSocketSession session = memberSession;
                groupExecutor.submit(() -> {
                    try {
                        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(chatMessage)));
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                });
            }
        }
    }

    private void handleCreateGroup(WebSocketSession session, String creator, Map<String, Object> data) throws IOException {
        String groupName = (String) data.get("name");
        String result = groupService.createGroup(groupName, creator);
        
        Map<String, Object> response = new HashMap<>();
        response.put("type", "CREATE_GROUP_RESULT");
        if (result.startsWith("SUCCESS_")) {
            response.put("success", true);
            response.put("groupId", Long.parseLong(result.split("_")[1]));
            response.put("name", groupName);
        } else {
            response.put("success", false);
            response.put("message", result);
        }
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
        broadcastOnlineUsers();
    }

    private void handleJoinGroup(WebSocketSession session, String username, Map<String, Object> data) throws IOException {
        Long groupId = ((Number) data.get("groupId")).longValue();
        String result = groupService.joinGroup(groupId, username);
        
        Map<String, Object> response = new HashMap<>();
        response.put("type", "JOIN_GROUP_RESULT");
        if ("SUCCESS".equals(result)) {
            response.put("success", true);
            response.put("groupId", groupId);
        } else {
            response.put("success", false);
            response.put("message", result);
        }
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
    }

    private void handleLeaveGroup(WebSocketSession session, String username, Map<String, Object> data) throws IOException {
        Long groupId = ((Number) data.get("groupId")).longValue();
        groupService.leaveGroup(groupId, username);
        
        Map<String, Object> response = new HashMap<>();
        response.put("type", "LEAVE_GROUP_RESULT");
        response.put("success", true);
        response.put("groupId", groupId);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
    }

    private void handleSearchGroup(WebSocketSession session, Map<String, Object> data) throws IOException {
        String keyword = (String) data.get("keyword");
        List<com.example.minichat.entity.Group> groups = groupService.searchGroups(keyword);
        
        Map<String, Object> response = new HashMap<>();
        response.put("type", "SEARCH_GROUP_RESULT");
        response.put("groups", groups);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
    }

    private void handleLoadHistory(WebSocketSession session, String username, Map<String, Object> data) throws IOException {
        String chatType = (String) data.get("chatType");
        
        Map<String, Object> response = new HashMap<>();
        response.put("type", "LOAD_HISTORY_RESULT");
        
        if ("private".equals(chatType)) {
            String target = (String) data.get("target");
            List<ChatMessage> messages = messageService.loadPrivateMessages(username, target);
            response.put("messages", messages);
            response.put("target", target);
        } else if ("group".equals(chatType)) {
            Long groupId = ((Number) data.get("groupId")).longValue();
            List<ChatMessage> messages = messageService.loadGroupMessages(groupId);
            response.put("messages", messages);
            response.put("groupId", groupId);
        }
        
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
    }

    private void handleAdminKick(WebSocketSession session, String admin, Map<String, Object> data) throws IOException {
        User adminUser = userService.getUser(admin);
        if (adminUser == null || !adminUser.isAdmin()) {
            return;
        }
        
        String target = (String) data.get("target");
        WebSocketSession targetSession = sessions.get(target);
        if (targetSession != null) {
            Map<String, String> kickMsg = new HashMap<>();
            kickMsg.put("type", "KICKED");
            kickMsg.put("reason", "管理员操作");
            targetSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(kickMsg)));
            targetSession.close();
        }
        userService.kickUser(target);
        sessions.remove(target);
        broadcastOnlineUsers();
    }

    private void handleAdminBan(WebSocketSession session, String admin, Map<String, Object> data) throws IOException {
        User adminUser = userService.getUser(admin);
        if (adminUser == null || !adminUser.isAdmin()) {
            return;
        }
        
        String target = (String) data.get("target");
        WebSocketSession targetSession = sessions.get(target);
        if (targetSession != null) {
            Map<String, String> banMsg = new HashMap<>();
            banMsg.put("type", "BANNED");
            banMsg.put("reason", "管理员操作");
            targetSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(banMsg)));
            targetSession.close();
        }
        userService.banUser(target);
        sessions.remove(target);
        broadcastOnlineUsers();
    }

    private void handleAdminUnban(WebSocketSession session, String admin, Map<String, Object> data) throws IOException {
        User adminUser = userService.getUser(admin);
        if (adminUser == null || !adminUser.isAdmin()) {
            return;
        }
        
        String target = (String) data.get("target");
        userService.unbanUser(target);
        broadcastOnlineUsers();
    }

    private void handleAdminBroadcast(WebSocketSession session, String admin, Map<String, Object> data) throws IOException {
        User adminUser = userService.getUser(admin);
        if (adminUser == null || !adminUser.isAdmin()) {
            return;
        }
        
        String content = (String) data.get("content");
        Map<String, Object> broadcast = new HashMap<>();
        broadcast.put("type", "SYSTEM_NOTICE");
        broadcast.put("content", content);
        broadcast.put("timestamp", messageService.getCurrentTime());
        
        String json = objectMapper.writeValueAsString(broadcast);
        for (WebSocketSession s : sessions.values()) {
            if (s.isOpen()) {
                s.sendMessage(new TextMessage(json));
            }
        }
    }

    private void broadcastOnlineUsers() throws IOException {
        Map<String, Object> response = new HashMap<>();
        response.put("type", "ONLINE_USERS");
        response.put("users", userService.getOnlineUsers());
        response.put("bannedUsers", userService.getBannedUsers());
        
        String json = objectMapper.writeValueAsString(response);
        for (WebSocketSession s : sessions.values()) {
            if (s.isOpen()) {
                s.sendMessage(new TextMessage(json));
            }
        }
    }

    private void sendUserGroups(String username) throws IOException {
        WebSocketSession session = sessions.get(username);
        if (session != null && session.isOpen()) {
            Map<String, Object> response = new HashMap<>();
            response.put("type", "USER_GROUPS");
            response.put("groups", groupService.getUserGroups(username));
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
        }
    }
}
