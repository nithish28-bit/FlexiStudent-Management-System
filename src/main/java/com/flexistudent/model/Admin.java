package com.flexistudent.model;

import com.flexistudent.model.enums.UserRole;

/**
 * Concrete Admin domain model.
 * Extends User representing administrator capabilities.
 */
public class Admin extends User {

    private static final long serialVersionUID = 1L;

    private String adminLevel = "SYSTEM"; // E.g., SYSTEM, DEPARTMENTAL

    public Admin() {
        super();
        setRole(UserRole.ADMIN);
    }

    public Admin(Integer userId, String username, String passwordHash, String email) {
        super(userId, username, passwordHash, UserRole.ADMIN, email);
    }

    public Admin(Integer userId, String username, String passwordHash, String email, String adminLevel) {
        super(userId, username, passwordHash, UserRole.ADMIN, email);
        this.adminLevel = adminLevel;
    }

    @Override
    public String getDashboardUrl() {
        return "/admin/dashboard";
    }

    @Override
    public String getDisplayName() {
        return getUsername() != null ? getUsername() : "Administrator";
    }

    public String getAdminLevel() {
        return adminLevel;
    }

    public void setAdminLevel(String adminLevel) {
        this.adminLevel = adminLevel;
    }

    @Override
    public String toString() {
        return "Admin{" +
                "userId=" + getUserId() +
                ", username='" + getUsername() + '\'' +
                ", email='" + getEmail() + '\'' +
                ", adminLevel='" + adminLevel + '\'' +
                '}';
    }
}
