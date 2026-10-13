package com.flexistudent.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * System roles for Role-Based Access Control (RBAC).
 */
public enum UserRole {
    ADMIN("ADMIN"),
    STUDENT("STUDENT");

    private final String value;

    UserRole(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static UserRole fromString(String text) {
        if (text == null) {
            return null;
        }
        for (UserRole role : UserRole.values()) {
            if (role.value.equalsIgnoreCase(text.trim())) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown UserRole: " + text);
    }

    @Override
    public String toString() {
        return value;
    }
}
