package com.flexistudent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexistudent.model.enums.RequestStatus;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO providing comprehensive metrics and breakdown for an individual Information Request.
 */
public class RequestReportDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer requestId;
    private String title;
    private String category;
    private String department;
    private String academicYear;
    private String targetGroup;
    private LocalDateTime deadline;
    private RequestStatus status;
    private boolean pastDeadline;
    private int fieldCount;

    // Fulfillment Metrics
    private int totalEligible;
    private int submittedCount;
    private int pendingCount;
    private int verifiedCount;
    private double completionPercentage;

    // Department Breakdown
    private List<DepartmentSummaryDto> departmentSummaries = new ArrayList<>();

    public RequestReportDto() {}

    @JsonProperty("id")
    public Integer getId() {
        return requestId;
    }

    public Integer getRequestId() {
        return requestId;
    }

    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public String getTargetGroup() {
        return targetGroup;
    }

    public void setTargetGroup(String targetGroup) {
        this.targetGroup = targetGroup;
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
        this.status = status;
    }

    public boolean isPastDeadline() {
        return pastDeadline;
    }

    public void setPastDeadline(boolean pastDeadline) {
        this.pastDeadline = pastDeadline;
    }

    public int getFieldCount() {
        return fieldCount;
    }

    public void setFieldCount(int fieldCount) {
        this.fieldCount = fieldCount;
    }

    public int getTotalEligible() {
        return totalEligible;
    }

    public void setTotalEligible(int totalEligible) {
        this.totalEligible = totalEligible;
    }

    public int getSubmittedCount() {
        return submittedCount;
    }

    public void setSubmittedCount(int submittedCount) {
        this.submittedCount = submittedCount;
    }

    public int getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(int pendingCount) {
        this.pendingCount = pendingCount;
    }

    public int getVerifiedCount() {
        return verifiedCount;
    }

    public void setVerifiedCount(int verifiedCount) {
        this.verifiedCount = verifiedCount;
    }

    public double getCompletionPercentage() {
        return completionPercentage;
    }

    public void setCompletionPercentage(double completionPercentage) {
        this.completionPercentage = completionPercentage;
    }

    public List<DepartmentSummaryDto> getDepartmentSummaries() {
        return departmentSummaries;
    }

    public void setDepartmentSummaries(List<DepartmentSummaryDto> departmentSummaries) {
        this.departmentSummaries = departmentSummaries != null ? departmentSummaries : new ArrayList<>();
    }
}
