package com.flexistudent.model;

import com.flexistudent.model.enums.FieldType;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain model representing an answer to a specific dynamic field
 * within a student's submission envelope.
 */
public class SubmissionAnswer implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer answerId;
    private Integer submissionId;
    private Integer fieldId;
    private String responseValue;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Relational helper metadata
    private String fieldName;
    private String fieldLabel;
    private FieldType fieldType;

    public SubmissionAnswer() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public SubmissionAnswer(Integer submissionId, Integer fieldId, String responseValue) {
        this.submissionId = submissionId;
        this.fieldId = fieldId;
        this.responseValue = responseValue;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Integer getAnswerId() {
        return answerId;
    }

    public void setAnswerId(Integer answerId) {
        this.answerId = answerId;
    }

    public Integer getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Integer submissionId) {
        this.submissionId = submissionId;
    }

    public Integer getFieldId() {
        return fieldId;
    }

    public void setFieldId(Integer fieldId) {
        this.fieldId = fieldId;
    }

    public String getResponseValue() {
        return responseValue;
    }

    public void setResponseValue(String responseValue) {
        this.responseValue = responseValue;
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

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getFieldLabel() {
        return fieldLabel;
    }

    public void setFieldLabel(String fieldLabel) {
        this.fieldLabel = fieldLabel;
    }

    public FieldType getFieldType() {
        return fieldType;
    }

    public void setFieldType(FieldType fieldType) {
        this.fieldType = fieldType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SubmissionAnswer that)) return false;
        return Objects.equals(submissionId, that.submissionId) &&
               Objects.equals(fieldId, that.fieldId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(submissionId, fieldId);
    }

    @Override
    public String toString() {
        return "SubmissionAnswer{" +
                "answerId=" + answerId +
                ", submissionId=" + submissionId +
                ", fieldId=" + fieldId +
                ", responseValue='" + responseValue + '\'' +
                '}';
    }
}
