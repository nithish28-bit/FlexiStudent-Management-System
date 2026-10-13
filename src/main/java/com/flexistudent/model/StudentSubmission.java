package com.flexistudent.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexistudent.model.enums.SubmissionStatus;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain model representing a student's submission envelope for an information request.
 * Composes multiple SubmissionAnswer objects and supports the frontend's
 * answers: Record<string, string> contract.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudentSubmission implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer submissionId;
    private Integer requestId;
    private Integer studentId;
    private SubmissionStatus status = SubmissionStatus.PENDING;
    private LocalDateTime assignedAt;
    private LocalDateTime submittedAt;
    private String receiptId;
    private boolean verified = false;
    private LocalDateTime verifiedAt;
    private Integer verifiedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Composition: 1 Submission -> Multiple Answers
    private List<SubmissionAnswer> answers = new ArrayList<>();

    // Optional navigational objects
    private InformationRequest request;
    private Student student;

    public StudentSubmission() {
        this.assignedAt = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public StudentSubmission(Integer submissionId, Integer requestId, Integer studentId) {
        this.submissionId = submissionId;
        this.requestId = requestId;
        this.studentId = studentId;
        this.status = SubmissionStatus.PENDING;
        this.assignedAt = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // --- Answers Composition Helpers ---

    public List<SubmissionAnswer> getAnswers() {
        return Collections.unmodifiableList(answers);
    }

    public void setAnswers(List<SubmissionAnswer> answers) {
        this.answers = answers != null ? new ArrayList<>(answers) : new ArrayList<>();
    }

    public void addAnswer(SubmissionAnswer answer) {
        if (answer != null) {
            answer.setSubmissionId(this.submissionId);
            this.answers.add(answer);
        }
    }

    /**
     * Converts the list of answers to a map of {fieldName: responseValue}
     * matching the frontend's `answers: Record<string, string>`.
     */
    public Map<String, String> getAnswersMap() {
        Map<String, String> map = new HashMap<>();
        for (SubmissionAnswer a : answers) {
            String key = a.getFieldName() != null ? a.getFieldName() : String.valueOf(a.getFieldId());
            map.put(key, a.getResponseValue());
        }
        return map;
    }

    // --- Domain Lifecycle Helpers ---

    /**
     * Marks this submission as completed, sets submitted timestamp, and assigns a receipt ID.
     */
    public void markCompleted() {
        this.status = SubmissionStatus.COMPLETED;
        this.submittedAt = LocalDateTime.now();
        if (this.receiptId == null || this.receiptId.isEmpty()) {
            this.receiptId = generateReceiptId();
        }
    }

    /**
     * Generates a unique, verifiable receipt ID: RCP-YYYYMMDD-XXXX
     */
    public static String generateReceiptId() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randPart = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "RCP-" + datePart + "-" + randPart;
    }

    public boolean isCompleted() {
        return status == SubmissionStatus.COMPLETED;
    }

    public boolean isPending() {
        return status == SubmissionStatus.PENDING;
    }

    public boolean isOverdue() {
        return status == SubmissionStatus.OVERDUE;
    }

    // --- Getters & Setters ---

    @JsonProperty("id")
    public Integer getId() {
        return submissionId;
    }

    public Integer getSubmissionId() {
        return submissionId;
    }

    @JsonAlias({"id", "submissionId", "submission_id"})
    public void setSubmissionId(Integer submissionId) {
        this.submissionId = submissionId;
        for (SubmissionAnswer a : answers) {
            a.setSubmissionId(submissionId);
        }
    }

    public Integer getRequestId() {
        return requestId;
    }

    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
    }

    public Integer getStudentId() {
        return studentId;
    }

    public void setStudentId(Integer studentId) {
        this.studentId = studentId;
    }

    public SubmissionStatus getStatus() {
        return status;
    }

    public void setStatus(SubmissionStatus status) {
        this.status = status != null ? status : SubmissionStatus.PENDING;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(LocalDateTime assignedAt) {
        this.assignedAt = assignedAt;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(String receiptId) {
        this.receiptId = receiptId;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public Integer getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(Integer verifiedBy) {
        this.verifiedBy = verifiedBy;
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

    public InformationRequest getRequest() {
        return request;
    }

    public void setRequest(InformationRequest request) {
        this.request = request;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StudentSubmission that)) return false;
        return Objects.equals(submissionId, that.submissionId) ||
               (Objects.equals(requestId, that.requestId) && Objects.equals(studentId, that.studentId));
    }

    @Override
    public int hashCode() {
        return Objects.hash(submissionId, requestId, studentId);
    }

    @Override
    public String toString() {
        return "StudentSubmission{" +
                "submissionId=" + submissionId +
                ", requestId=" + requestId +
                ", studentId=" + studentId +
                ", status=" + status +
                ", receiptId='" + receiptId + '\'' +
                ", answersCount=" + answers.size() +
                '}';
    }
}
