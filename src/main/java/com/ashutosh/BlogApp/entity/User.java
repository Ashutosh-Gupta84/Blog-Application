package com.ashutosh.BlogApp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    // BCrypt hash, never the plain-text password
    @Column(nullable = false)
    private String password;

    // USER or ADMIN (older rows without a role count as USER)
    @Column(length = 20)
    private String role;

    public String effectiveRole() {
        return role == null ? "USER" : role;
    }
}
