package com.flexistudent.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexistudent.model.enums.RequestStatus;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Domain model representing an administrative information request envelope.
 * Encapsulates form metadata and composes multiple dynamic fields.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InformationRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer requestId;
    private String title;
    private String description;
    private String department = "All";
    private String academicYear = "All";
    private String targetGroup = "All Students";
    private String category = "General";
    private LocalDateTime deadline;
    private RequestStatus status = RequestStatus.DRAFT;
    private Integer createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Composition: One Request contains Multiple Dynamic Fields
    private List<DynamicField> fields = new ArrayList<>();

    public InformationRequest() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public InformationRequest(Integer requestId, String title, String description,
                              LocalDateTime deadline, Integer createdBy) {
        this.requestId = requestId;
        this.title = title;
        this.description = description;
        this.deadline = deadline;
        this.createdBy = createdBy;
        this.status = RequestStatus.DRAFT;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // --- Dynamic Field Composition Helpers ---

    public List<DynamicField> getFields() {
        return Collections.unmodifiableList(fields);
    }

    public void setFields(List<DynamicField> fields) {
        this.fields = fields != null ? new ArrayList<>(fields) : new ArrayList<>();
    }

    public void addField(DynamicField field) {
        if (field != null) {
            field.setRequestId(this.requestId);
            this.fields.add(field);
        }
    }

    public boolean removeField(DynamicField field) {
        return this.fields.remove(field);
    }

    // --- Domain Logic & Business Rules ---

    public boolean isPastDeadline() {
        return deadline != null && LocalDateTime.now().isAfter(deadline);
    }

    public boolean isOpenForSubmission() {
        return status == RequestStatus.PUBLISHED && !isPastDeadline();
    }

    public boolean isDraft() {
        return status == RequestStatus.DRAFT;
    }

    public boolean isPublished() {
        return status == RequestStatus.PUBLISHED;
    }

    public boolean isClosed() {
        return status == RequestStatus.CLOSED;
    }

    /**
     * Checks if this information request applies to a student's department and academic year.
     */
    public boolean isApplicableTo(String studentDept, int studentYear) {
        boolean deptMatches = department == null
                || "All".equalsIgnoreCase(department)
                || (studentDept != null && department.equalsIgnoreCase(studentDept.trim()));

        String sYear = String.valueOf(studentYear);

        // Check if academic year specifies a year of study (e.g., "4th Year", "Year 4", "4")
        boolean academicYearMatches;
        if (academicYear == null || "All".equalsIgnoreCase(academicYear) || academicYear.matches(".*20\\d{2}.*")) {
            academicYearMatches = true;
        } else {
            academicYearMatches = academicYear.contains(sYear);
        }

        // Check if target group specifies a year of study (e.g., "4th Year", "1st Year", etc.)
        boolean targetGroupMatches;
        if (targetGroup == null || "All".equalsIgnoreCase(targetGroup) || "All Students".equalsIgnoreCase(targetGroup) || "Hostellers".equalsIgnoreCase(targetGroup)) {
            targetGroupMatches = true;
        } else if (targetGroup.contains("1") || targetGroup.contains("2") || targetGroup.contains("3") || targetGroup.contains("4")) {
            targetGroupMatches = targetGroup.contains(sYear);
        } else {
            targetGroupMatches = true;
        }

        return deptMatches && academicYearMatches && targetGroupMatches;
    }

    // --- Frontend Property Aliases (InformationRequest compatibility) ---

    @JsonProperty("id")
    public Integer getId() {
        return requestId;
    }

    // --- Getters & Setters with Encapsulation ---

    public Integer getRequestId() {
        return requestId;
    }

    @JsonAlias({"id", "requestId", "request_id"})
    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
        // propagate to child fields if present
        for (DynamicField f : fields) {
            f.setRequestId(requestId);
        }
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title != null && title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title cannot be empty");
        }
        this.title = title != null ? title.trim() : null;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description != null ? description.trim() : null;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department != null ? department.trim() : "All";
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear != null ? academicYear.trim() : "All";
    }

    public String getTargetGroup() {
        return targetGroup;
    }

    public void setTargetGroup(String targetGroup) {
        this.targetGroup = targetGroup != null ? targetGroup.trim() : "All Students";
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category != null ? category.trim() : "General";
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status != null ? status : RequestStatus.DRAFT;
    }

    public Integer getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Integer createdBy) {
        this.createdBy = createdBy;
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
        if (!(o instanceof InformationRequest that)) return false;
        return Objects.equals(requestId, that.requestId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(requestId);
    }

    @Override
    public String toString() {
        return "InformationRequest{" +
                "requestId=" + requestId +
                ", title='" + title + '\'' +
                ", department='" + department + '\'' +
                ", status=" + status +
                ", deadline=" + deadline +
                ", fieldsCount=" + fields.size() +
                '}';
    }
}
