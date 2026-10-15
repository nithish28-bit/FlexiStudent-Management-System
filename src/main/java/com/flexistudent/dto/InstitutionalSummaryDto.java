package com.flexistudent.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO providing college-wide aggregate fulfillment metrics and per-request compliance rollups.
 */
public class InstitutionalSummaryDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private int totalRequests;
    private int publishedRequests;
    private int draftRequests;
    private int closedRequests;

    private int totalEligibleSubmissions;
    private int totalCompletedSubmissions;
    private int totalPendingSubmissions;
    private int totalVerifiedSubmissions;
    private double overallCompletionPercentage;

    private List<RequestReportDto> requestReports = new ArrayList<>();

    public InstitutionalSummaryDto() {}

    public int getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(int totalRequests) {
        this.totalRequests = totalRequests;
    }

    public int getPublishedRequests() {
        return publishedRequests;
    }

    public void setPublishedRequests(int publishedRequests) {
        this.publishedRequests = publishedRequests;
    }

    public int getDraftRequests() {
        return draftRequests;
    }

    public void setDraftRequests(int draftRequests) {
        this.draftRequests = draftRequests;
    }

    public int getClosedRequests() {
        return closedRequests;
    }

    public void setClosedRequests(int closedRequests) {
        this.closedRequests = closedRequests;
    }

    public int getTotalEligibleSubmissions() {
        return totalEligibleSubmissions;
    }

    public void setTotalEligibleSubmissions(int totalEligibleSubmissions) {
        this.totalEligibleSubmissions = totalEligibleSubmissions;
    }

    public int getTotalCompletedSubmissions() {
        return totalCompletedSubmissions;
    }

    public void setTotalCompletedSubmissions(int totalCompletedSubmissions) {
        this.totalCompletedSubmissions = totalCompletedSubmissions;
    }

    public int getTotalPendingSubmissions() {
        return totalPendingSubmissions;
    }

    public void setTotalPendingSubmissions(int totalPendingSubmissions) {
        this.totalPendingSubmissions = totalPendingSubmissions;
    }

    public int getTotalVerifiedSubmissions() {
        return totalVerifiedSubmissions;
    }

    public void setTotalVerifiedSubmissions(int totalVerifiedSubmissions) {
        this.totalVerifiedSubmissions = totalVerifiedSubmissions;
    }

    public double getOverallCompletionPercentage() {
        return overallCompletionPercentage;
    }

    public void setOverallCompletionPercentage(double overallCompletionPercentage) {
        this.overallCompletionPercentage = overallCompletionPercentage;
    }

    public List<RequestReportDto> getRequestReports() {
        return requestReports;
    }

    public void setRequestReports(List<RequestReportDto> requestReports) {
        this.requestReports = requestReports != null ? requestReports : new ArrayList<>();
    }
}
