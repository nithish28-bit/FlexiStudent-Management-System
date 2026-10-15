package com.flexistudent.dto;

import java.io.Serializable;

/**
 * DTO representing department-level submission metrics for an information request.
 */
public class DepartmentSummaryDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private String department;
    private int totalEligible;
    private int submittedCount;
    private int pendingCount;
    private int verifiedCount;
    private double completionPercentage;

    public DepartmentSummaryDto() {}

    public DepartmentSummaryDto(String department, int totalEligible, int submittedCount, int verifiedCount) {
        this.department = department;
        this.totalEligible = Math.max(0, totalEligible);
        this.submittedCount = Math.max(0, submittedCount);
        this.pendingCount = Math.max(0, this.totalEligible - this.submittedCount);
        this.verifiedCount = Math.max(0, verifiedCount);
        this.completionPercentage = this.totalEligible > 0
                ? Math.round(((double) this.submittedCount / this.totalEligible) * 1000.0) / 10.0
                : 0.0;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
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
}
