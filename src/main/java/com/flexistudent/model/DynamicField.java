package com.flexistudent.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flexistudent.model.enums.FieldType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Domain model representing a dynamic form field.
 * Allows administrators to add custom input fields dynamically at runtime.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DynamicField implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LoggerFactory.getLogger(DynamicField.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private Integer fieldId;
    private Integer requestId;
    private String fieldName;
    private String fieldLabel;
    private FieldType fieldType;
    private String placeholder;
    private boolean required = true;
    private String optionsJson;
    private String helpText;
    private int displayOrder = 0;
    private LocalDateTime createdAt;

    public DynamicField() {
        this.createdAt = LocalDateTime.now();
    }

    public DynamicField(Integer fieldId, Integer requestId, String fieldName, String fieldLabel,
                        FieldType fieldType, boolean required, int displayOrder) {
        this.fieldId = fieldId;
        this.requestId = requestId;
        this.fieldName = fieldName;
        this.fieldLabel = fieldLabel;
        this.fieldType = fieldType;
        this.required = required;
        this.displayOrder = displayOrder;
        this.createdAt = LocalDateTime.now();
    }

    // --- Options Helper Methods ---

    /**
     * Parses optionsJson into a typed List of strings.
     * Supports standard JSON array as well as comma-separated values.
     */
    public List<String> getOptions() {
        if (optionsJson == null || optionsJson.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return OBJECT_MAPPER.readValue(optionsJson, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            // Fallback: parse comma-separated values
            List<String> list = new ArrayList<>();
            for (String part : optionsJson.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    list.add(trimmed);
                }
            }
            return list;
        }
    }

    /**
     * Serializes a list of option strings into optionsJson.
     */
    public void setOptions(List<String> options) {
        if (options == null || options.isEmpty()) {
            this.optionsJson = null;
        } else {
            try {
                this.optionsJson = OBJECT_MAPPER.writeValueAsString(options);
            } catch (Exception e) {
                LOGGER.error("Failed to serialize options for field {}: {}", fieldName, e.getMessage());
                this.optionsJson = null;
            }
        }
    }

    /**
     * Validates a candidate value against this field's definition.
     * Supports TEXT, TEXTAREA, NUMBER, EMAIL, DATE, URL, and SELECT.
     *
     * @param value candidate submission value
     * @return null if valid, error message string if invalid
     */
    public String validateValue(String value) {
        String label = (fieldLabel != null && !fieldLabel.trim().isEmpty()) ? fieldLabel : fieldName;

        if (required && (value == null || value.trim().isEmpty())) {
            return label + " is required.";
        }

        if (value == null || value.trim().isEmpty()) {
            return null; // Optional and empty is valid
        }

        String trimmed = value.trim();

        if (fieldType == FieldType.NUMBER) {
            try {
                Double.parseDouble(trimmed);
            } catch (NumberFormatException e) {
                return label + " must be a valid number.";
            }
        } else if (fieldType == FieldType.EMAIL) {
            if (!trimmed.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")) {
                return label + " must be a valid email address.";
            }
        } else if (fieldType == FieldType.DATE) {
            try {
                java.time.LocalDate.parse(trimmed);
            } catch (Exception e) {
                return label + " must be a valid date in YYYY-MM-DD format.";
            }
        } else if (fieldType == FieldType.URL) {
            if (!trimmed.matches("^(https?://).+")) {
                return label + " must be a valid URL starting with http:// or https://.";
            }
        } else if (fieldType == FieldType.SELECT) {
            List<String> available = getOptions();
            if (!available.isEmpty() && !available.contains(trimmed)) {
                return label + " must be one of: " + available;
            }
        } else if (fieldType == FieldType.TEXT || fieldType == FieldType.TEXTAREA) {
            if (trimmed.length() > 65535) {
                return label + " exceeds maximum allowed length.";
            }
        }

        return null;
    }

    // --- Frontend Property Aliases (FormField compatibility) ---

    public Integer getId() {
        return fieldId;
    }

    public String getName() {
        return fieldName;
    }

    public String getLabel() {
        return fieldLabel;
    }

    public FieldType getType() {
        return fieldType;
    }

    // --- Getters & Setters with Validation ---

    public Integer getFieldId() {
        return fieldId;
    }

    @JsonAlias({"id", "fieldId"})
    public void setFieldId(Integer fieldId) {
        this.fieldId = fieldId;
    }

    public Integer getRequestId() {
        return requestId;
    }

    @JsonAlias({"requestId", "request_id"})
    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
    }

    public String getFieldName() {
        return fieldName;
    }

    @JsonAlias({"name", "fieldName", "field_name"})
    public void setFieldName(String fieldName) {
        this.fieldName = fieldName != null ? fieldName.trim() : null;
    }

    public String getFieldLabel() {
        return fieldLabel;
    }

    @JsonAlias({"label", "fieldLabel", "field_label"})
    public void setFieldLabel(String fieldLabel) {
        this.fieldLabel = fieldLabel != null ? fieldLabel.trim() : null;
    }

    public FieldType getFieldType() {
        return fieldType;
    }

    @JsonAlias({"type", "fieldType", "field_type"})
    public void setFieldType(FieldType fieldType) {
        this.fieldType = fieldType;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder != null ? placeholder.trim() : null;
    }

    public boolean isRequired() {
        return required;
    }

    @JsonAlias({"required", "is_required", "isRequired"})
    public void setRequired(boolean required) {
        this.required = required;
    }

    public String getOptionsJson() {
        return optionsJson;
    }

    public void setOptionsJson(String optionsJson) {
        this.optionsJson = optionsJson;
    }

    public String getHelpText() {
        return helpText;
    }

    @JsonAlias({"helpText", "help_text"})
    public void setHelpText(String helpText) {
        this.helpText = helpText != null ? helpText.trim() : null;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    @JsonAlias({"displayOrder", "display_order"})
    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DynamicField that)) return false;
        return Objects.equals(fieldId, that.fieldId) &&
               Objects.equals(requestId, that.requestId) &&
               Objects.equals(fieldName, that.fieldName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fieldId, requestId, fieldName);
    }

    @Override
    public String toString() {
        return "DynamicField{" +
                "fieldId=" + fieldId +
                ", requestId=" + requestId +
                ", fieldName='" + fieldName + '\'' +
                ", fieldLabel='" + fieldLabel + '\'' +
                ", fieldType=" + fieldType +
                ", required=" + required +
                ", displayOrder=" + displayOrder +
                '}';
    }
}
