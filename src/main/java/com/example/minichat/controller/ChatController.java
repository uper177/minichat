package com.example.minichat.controller;

import com.example.minichat.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class ChatController {

    private final UserService userService;

    public ChatController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/")
    public String index() {
        return "login";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/register")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> register(@RequestParam String username, @RequestParam String password) {
        Map<String, Object> response = new HashMap<>();
        String result = userService.register(username, password);
        if ("SUCCESS".equals(result)) {
            response.put("success", true);
        } else {
            response.put("success", false);
            response.put("message", result);
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> login(@RequestParam String username, @RequestParam String password,
                                                      HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();
        String ipAddress = request.getRemoteAddr();
        String result = userService.login(username, password, request.getSession().getId(), ipAddress);
        
        switch (result) {
            case "LOGIN_OK":
                request.getSession().setAttribute("username", username);
                request.getSession().setAttribute("isAdmin", "admin".equals(username));
                response.put("success", true);
                response.put("redirect", "/chat");
                break;
            case "LOGIN_BANNED":
                response.put("success", false);
                response.put("message", "您的账号已被管理员禁止登录");
                break;
            case "LOGIN_ONLINE":
                response.put("success", false);
                response.put("message", "该用户已在线");
                break;
            default:
                response.put("success", false);
                response.put("message", "用户名或密码错误");
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/chat")
    public String chat(HttpSession session, @RequestParam(required = false) String username, Model model) {
        if (username != null) {
            model.addAttribute("username", username);
            model.addAttribute("isAdmin", "admin".equals(username));
            return "chat";
        }
        String sessionUsername = (String) session.getAttribute("username");
        if (sessionUsername == null) {
            return "redirect:/login";
        }
        model.addAttribute("username", sessionUsername);
        model.addAttribute("isAdmin", session.getAttribute("isAdmin"));
        return "chat";
    }

    @GetMapping("/admin")
    public String admin(HttpSession session, Model model) {
        String username = (String) session.getAttribute("username");
        if (username == null || !"admin".equals(username)) {
            return "redirect:/login";
        }
        model.addAttribute("username", username);
        return "admin";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        userService.logout(session.getId());
        session.invalidate();
        return "redirect:/login";
    }
}
