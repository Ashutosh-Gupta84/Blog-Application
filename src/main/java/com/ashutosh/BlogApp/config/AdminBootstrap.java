package com.ashutosh.BlogApp.config;

import com.ashutosh.BlogApp.repository.UserRepository;
import com.ashutosh.BlogApp.service.AuthService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** On startup, gives the ADMIN role to existing users listed in ADMIN_USERNAMES. */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final AuthService authService;

    public AdminBootstrap(UserRepository userRepository, AuthService authService) {
        this.userRepository = userRepository;
        this.authService = authService;
    }

    @Override
    public void run(ApplicationArguments args) {
        userRepository.findAll().stream()
                .filter(user -> authService.isConfiguredAdmin(user.getUsername()))
                .filter(user -> !"ADMIN".equals(user.getRole()))
                .forEach(user -> {
                    user.setRole("ADMIN");
                    userRepository.save(user);
                });
    }
}
