package com.flexistudent.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Status lifecycle of a student submission:
 * 'Pending' | 'Completed' | 'Overdue'
 */
public enum SubmissionStatus {
    PENDING("Pending"),
    COMPLETED("Completed"),
    OVERDUE("Overdue");

    private final String value;

    SubmissionStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static SubmissionStatus fromString(String text) {
        if (text == null) {
            return null;
        }
        for (SubmissionStatus status : SubmissionStatus.values()) {
            if (status.value.equalsIgnoreCase(text.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown SubmissionStatus: " + text);
    }

    @Override
    public String toString() {
        return value;
    }
}
