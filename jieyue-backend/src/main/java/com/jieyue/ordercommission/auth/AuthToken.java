package com.jieyue.ordercommission.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "auth_tokens")
public class AuthToken {

    @Id
    @Column(length = 64, nullable = false)
    private String token;

    @Column(length = 64, nullable = false)
    private String username;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected AuthToken() {
    }

    public AuthToken(String token, String username, LocalDateTime createdAt) {
        this.token = token;
        this.username = username;
        this.createdAt = createdAt;
    }

    public String getToken() {
        return token;
    }

    public String getUsername() {
        return username;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
