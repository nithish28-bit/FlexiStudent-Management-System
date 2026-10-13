package com.flexistudent.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Status lifecycle of an Information Request:
 * 'Draft' | 'Published' | 'Closed'
 */
public enum RequestStatus {
    DRAFT("Draft"),
    PUBLISHED("Published"),
    CLOSED("Closed");

    private final String value;

    RequestStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static RequestStatus fromString(String text) {
        if (text == null) {
            return null;
        }
        for (RequestStatus status : RequestStatus.values()) {
            if (status.value.equalsIgnoreCase(text.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown RequestStatus: " + text);
    }

    @Override
    public String toString() {
        return value;
    }
}
