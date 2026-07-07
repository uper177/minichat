package com.example.minichat.service;

import com.example.minichat.entity.User;
import com.example.minichat.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final Map<String, String> sessionToUsername = new java.util.concurrent.ConcurrentHashMap<>();

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean login(String username, String sessionId) {
        if (isBanned(username)) {
            return false;
        }
        if (userRepository.existsByUsernameAndIsOnlineTrue(username)) {
            return false;
        }
        boolean isAdmin = "admin".equals(username);
        User user = userRepository.findById(username).orElse(new User());
        user.setUsername(username);
        user.setSessionId(sessionId);
        user.setAdmin(isAdmin);
        user.setOnline(true);
        user.setBanned(false);
        userRepository.save(user);
        sessionToUsername.put(sessionId, username);
        return true;
    }

    public void logout(String sessionId) {
        String username = sessionToUsername.remove(sessionId);
        if (username != null) {
            userRepository.findById(username).ifPresent(user -> {
                user.setOnline(false);
                userRepository.save(user);
            });
        }
    }

    public User getUser(String username) {
        return userRepository.findById(username).orElse(null);
    }

    public User getUserBySessionId(String sessionId) {
        String username = sessionToUsername.get(sessionId);
        return username != null ? userRepository.findById(username).orElse(null) : null;
    }

    public Map<String, User> getOnlineUsers() {
        Map<String, User> onlineUsers = new HashMap<>();
        List<User> users = userRepository.findByIsOnlineTrue();
        users.forEach(user -> onlineUsers.put(user.getUsername(), user));
        return onlineUsers;
    }

    public void kickUser(String username) {
        userRepository.findById(username).ifPresent(user -> {
            sessionToUsername.remove(user.getSessionId());
            user.setOnline(false);
            userRepository.save(user);
        });
    }

    public void banUser(String username) {
        kickUser(username);
        userRepository.findById(username).ifPresent(user -> {
            user.setBanned(true);
            userRepository.save(user);
        });
    }

    public void unbanUser(String username) {
        userRepository.findById(username).ifPresent(user -> {
            user.setBanned(false);
            userRepository.save(user);
        });
    }

    public boolean isBanned(String username) {
        return userRepository.existsByUsernameAndIsBannedTrue(username);
    }

    public Map<String, User> getBannedUsers() {
        Map<String, User> bannedUsers = new HashMap<>();
        List<User> users = userRepository.findByIsBannedTrue();
        users.forEach(user -> bannedUsers.put(user.getUsername(), user));
        return bannedUsers;
    }
}
