package com.example.minichat.controller;

import com.example.minichat.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ChatController {

    private final UserService userService;

    public ChatController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username, HttpSession session, Model model) {
        if (userService.isBanned(username)) {
            model.addAttribute("error", "该用户已被禁止登录");
            return "login";
        }
        boolean success = userService.login(username, session.getId());
        if (success) {
            session.setAttribute("username", username);
            session.setAttribute("isAdmin", "admin".equals(username));
            return "redirect:/chat";
        } else {
            model.addAttribute("error", "用户已在线或用户名无效");
            return "login";
        }
    }

    @GetMapping("/chat")
    public String chat(HttpSession session, Model model) {
        String username = (String) session.getAttribute("username");
        if (username == null) {
            return "redirect:/";
        }
        model.addAttribute("username", username);
        model.addAttribute("isAdmin", session.getAttribute("isAdmin"));
        return "chat";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        userService.logout(session.getId());
        session.invalidate();
        return "redirect:/";
    }
}
