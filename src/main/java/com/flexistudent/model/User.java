package com.flexistudent.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.flexistudent.model.enums.UserRole;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Abstract base class representing a generic system user.
 * Demonstrates OOP abstraction and encapsulation.
 */
public abstract class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer userId;
    private String username;

    @JsonIgnore
    private String passwordHash;

    private UserRole role;
    private String email;
    private boolean active = true;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected User() {
    }

    protected User(Integer userId, String username, String passwordHash, UserRole role, String email) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.email = email;
        this.active = true;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // --- Abstract Polymorphic Methods ---

    /**
     * Polymorphic method returning role-specific dashboard routing URL.
     */
    public abstract String getDashboardUrl();

    /**
     * Polymorphic method returning user-friendly display name.
     */
    public abstract String getDisplayName();

    // --- Role-Based Permission Helpers ---

    public boolean hasRole(UserRole targetRole) {
        return this.role != null && this.role == targetRole;
    }

    public boolean isAdmin() {
        return hasRole(UserRole.ADMIN);
    }

    public boolean isStudent() {
        return hasRole(UserRole.STUDENT);
    }

    // --- Getters and Setters with Encapsulation & Validation ---

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        if (username != null && username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        this.username = username != null ? username.trim() : null;
    }

    @JsonIgnore
    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email != null && !email.contains("@")) {
            throw new IllegalArgumentException("Invalid email format");
        }
        this.email = email != null ? email.trim() : null;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User user)) return false;
        return Objects.equals(userId, user.userId) &&
               Objects.equals(username, user.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, username);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{" +
                "userId=" + userId +
                ", username='" + username + '\'' +
                ", role=" + role +
                ", email='" + email + '\'' +
                ", active=" + active +
                '}';
    }
}
