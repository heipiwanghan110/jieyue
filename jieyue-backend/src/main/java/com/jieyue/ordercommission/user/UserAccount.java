package com.jieyue.ordercommission.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_accounts")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 64)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private UserRole role;

    @Column(length = 64)
    private String assigneeName;

    @Column(length = 64)
    private String salesGroup;

    @Column(length = 512)
    private String passwordCipher;

    @Column(nullable = false, columnDefinition = "TINYINT(1) DEFAULT 1")
    private boolean enabled = true;

    protected UserAccount() {
    }

    public UserAccount(String username, String passwordHash, String displayName, UserRole role) {
        this(username, passwordHash, displayName, role, null, null);
    }

    public UserAccount(
            String username,
            String passwordHash,
            String displayName,
            UserRole role,
            String assigneeName,
            String salesGroup
    ) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.role = role;
        this.assigneeName = assigneeName;
        this.salesGroup = salesGroup;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public UserRole getRole() {
        return role;
    }

    public String getAssigneeName() {
        return assigneeName;
    }

    public String getSalesGroup() {
        return salesGroup;
    }

    public void updateProfile(String displayName, UserRole role, String assigneeName, String salesGroup) {
        this.displayName = displayName;
        this.role = role;
        this.assigneeName = assigneeName;
        this.salesGroup = salesGroup;
    }

    public String getPasswordCipher() {
        return passwordCipher;
    }

    public boolean isPasswordRevealable() {
        return passwordCipher != null && !passwordCipher.isBlank();
    }

    public void updatePasswordCredentials(String passwordHash, String passwordCipher) {
        this.passwordHash = passwordHash;
        this.passwordCipher = passwordCipher;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
