package com.example.minichat.service;

import com.example.minichat.entity.User;
import com.example.minichat.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final Map<String, String> sessionToUsername = new java.util.concurrent.ConcurrentHashMap<>();

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        initAdminUser();
    }

    private void initAdminUser() {
        if (!userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setAdmin(true);
            admin.setOnline(false);
            admin.setBanned(false);
            userRepository.save(admin);
        }
    }

    public String register(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            return "用户名不能为空";
        }
        if (password == null || password.length() < 6) {
            return "密码长度不能少于6位";
        }
        if (userRepository.existsByUsername(username)) {
            return "用户名已存在";
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setAdmin(false);
        user.setOnline(false);
        user.setBanned(false);
        userRepository.save(user);
        return "SUCCESS";
    }

    public String login(String username, String password, String sessionId, String ipAddress) {
        if (!userRepository.existsByUsername(username)) {
            return "LOGIN_FAIL";
        }
        User user = userRepository.findByUsername(username);
        if (user.isBanned()) {
            return "LOGIN_BANNED";
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            return "LOGIN_FAIL";
        }
        if (user.isOnline()) {
            return "LOGIN_ONLINE";
        }
        user.setSessionId(sessionId);
        user.setIpAddress(ipAddress);
        user.setLoginTime(LocalDateTime.now());
        user.setOnline(true);
        userRepository.save(user);
        sessionToUsername.put(sessionId, username);
        return "LOGIN_OK";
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
        List<User> users = userRepository.findByOnlineTrue();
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
        return userRepository.existsByUsernameAndBannedTrue(username);
    }

    public Map<String, User> getBannedUsers() {
        Map<String, User> bannedUsers = new HashMap<>();
        List<User> users = userRepository.findByBannedTrue();
        users.forEach(user -> bannedUsers.put(user.getUsername(), user));
        return bannedUsers;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}
