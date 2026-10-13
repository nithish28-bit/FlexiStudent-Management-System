package com.flexistudent.dto;

import com.flexistudent.model.Admin;
import com.flexistudent.model.Student;
import com.flexistudent.model.User;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Data Transfer Object for User information.
 * Excludes password hashes and sensitive authentication secrets.
 */
public class UserDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer userId;
    private String username;
    private String email;
    private String role;
    private String displayName;
    private String dashboardUrl;

    // Student-specific fields (null for Admin)
    private Integer studentId;
    private String registerNumber;
    private String department;
    private Integer yearOfStudy;
    private String section;
    private String phoneNumber;
    private BigDecimal cgpa;
    private String mentorName;
    private String avatarColor;

    public UserDto() {
    }

    /**
     * Factory method creating a safe UserDto from a User entity.
     */
    public static UserDto fromUser(User user) {
        if (user == null) {
            return null;
        }

        UserDto dto = new UserDto();
        dto.setUserId(user.getUserId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole() != null ? user.getRole().getValue() : null);
        dto.setDisplayName(user.getDisplayName());
        dto.setDashboardUrl(user.getDashboardUrl());

        if (user instanceof Student student) {
            dto.setStudentId(student.getStudentId());
            dto.setRegisterNumber(student.getRegisterNumber());
            dto.setDepartment(student.getDepartment());
            dto.setYearOfStudy(student.getYearOfStudy());
            dto.setSection(student.getSection());
            dto.setPhoneNumber(student.getPhoneNumber());
            dto.setCgpa(student.getCgpa());
            dto.setMentorName(student.getMentorName());
            dto.setAvatarColor(student.getAvatarColor());
        }

        return dto;
    }

    // --- Getters & Setters ---

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getDashboardUrl() {
        return dashboardUrl;
    }

    public void setDashboardUrl(String dashboardUrl) {
        this.dashboardUrl = dashboardUrl;
    }

    public Integer getStudentId() {
        return studentId;
    }

    public void setStudentId(Integer studentId) {
        this.studentId = studentId;
    }

    public String getRegisterNumber() {
        return registerNumber;
    }

    public void setRegisterNumber(String registerNumber) {
        this.registerNumber = registerNumber;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Integer getYearOfStudy() {
        return yearOfStudy;
    }

    public void setYearOfStudy(Integer yearOfStudy) {
        this.yearOfStudy = yearOfStudy;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public BigDecimal getCgpa() {
        return cgpa;
    }

    public void setCgpa(BigDecimal cgpa) {
        this.cgpa = cgpa;
    }

    public String getMentorName() {
        return mentorName;
    }

    public void setMentorName(String mentorName) {
        this.mentorName = mentorName;
    }

    public String getAvatarColor() {
        return avatarColor;
    }

    public void setAvatarColor(String avatarColor) {
        this.avatarColor = avatarColor;
    }
}
