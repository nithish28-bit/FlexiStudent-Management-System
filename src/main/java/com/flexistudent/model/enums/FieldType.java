package com.flexistudent.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Supported dynamic form field types matching frontend FieldType definition:
 * 'text' | 'textarea' | 'number' | 'email' | 'date' | 'url' | 'select'
 */
public enum FieldType {
    TEXT("text"),
    TEXTAREA("textarea"),
    NUMBER("number"),
    EMAIL("email"),
    DATE("date"),
    URL("url"),
    SELECT("select");

    private final String value;

    FieldType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static FieldType fromString(String text) {
        if (text == null) {
            return null;
        }
        for (FieldType ft : FieldType.values()) {
            if (ft.value.equalsIgnoreCase(text.trim())) {
                return ft;
            }
        }
        throw new IllegalArgumentException("Unknown FieldType: " + text);
    }

    @Override
    public String toString() {
        return value;
    }
}
