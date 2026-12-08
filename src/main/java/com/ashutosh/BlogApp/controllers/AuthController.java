package com.ashutosh.BlogApp.controllers;

import com.ashutosh.BlogApp.service.AuthService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/signup")
    public String showSignupPage() {
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@RequestParam String username,
                         @RequestParam String password,
                         @RequestParam("confirm-password") String confirmPassword,
                         Model model) {
        try {
            authService.registerUser(username, password, confirmPassword);
            return "redirect:/auth/login?success=true";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("username", username);
            return "signup";
        }
    }

    // POST /auth/login is handled by Spring Security's form login (see SecurityConfig).
    @GetMapping("/login")
    public String showLoginPage() {
        return "login";
    }
}
