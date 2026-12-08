package com.ashutosh.BlogApp.service;

import com.ashutosh.BlogApp.entity.User;
import com.ashutosh.BlogApp.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Set<String> adminUsernames;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       @Value("${app.admin-usernames:}") String adminUsernames) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsernames = Arrays.stream(adminUsernames.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toSet());
    }

    public boolean isConfiguredAdmin(String username) {
        return adminUsernames.contains(username);
    }

    /**
     * Registers a new user with a BCrypt-hashed password.
     * Login itself is handled by Spring Security (see SecurityConfig).
     */
    public void registerUser(String username, String rawPassword, String confirmPassword) {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (!rawPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        if (userRepository.findByUsername(name).isPresent()) {
            throw new IllegalArgumentException("Username is already taken.");
        }

        User user = new User();
        user.setUsername(name);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(isConfiguredAdmin(name) ? "ADMIN" : "USER");
        userRepository.save(user);
    }
}
