package com.flexistudent.model;

import com.flexistudent.model.enums.UserRole;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Concrete Student domain model extending User.
 * Encapsulates student academic and contact profile attributes.
 */
public class Student extends User {

    private static final long serialVersionUID = 1L;

    private Integer studentId;
    private String registerNumber;
    private String fullName;
    private String department;
    private int yearOfStudy;
    private String section;
    private String phoneNumber;
    private BigDecimal cgpa = BigDecimal.ZERO;
    private String mentorName;
    private String avatarColor = "#3B82F6";

    public Student() {
        super();
        setRole(UserRole.STUDENT);
    }

    public Student(Integer userId, String username, String passwordHash, String email,
                   String registerNumber, String fullName, String department, int yearOfStudy) {
        super(userId, username, passwordHash, UserRole.STUDENT, email);
        this.registerNumber = registerNumber;
        this.fullName = fullName;
        this.department = department;
        setYearOfStudy(yearOfStudy);
    }

    @Override
    public String getDashboardUrl() {
        return "/student/dashboard";
    }

    @Override
    public String getDisplayName() {
        return fullName != null && !fullName.trim().isEmpty() ? fullName : getUsername();
    }

    // --- Getters & Setters with Validation ---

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
        this.registerNumber = registerNumber != null ? registerNumber.trim().toUpperCase() : null;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName != null ? fullName.trim() : null;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department != null ? department.trim() : null;
    }

    public int getYearOfStudy() {
        return yearOfStudy;
    }

    public void setYearOfStudy(int yearOfStudy) {
        if (yearOfStudy < 1 || yearOfStudy > 6) {
            throw new IllegalArgumentException("Year of study must be between 1 and 6");
        }
        this.yearOfStudy = yearOfStudy;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section != null ? section.trim().toUpperCase() : null;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber != null ? phoneNumber.trim() : null;
    }

    public BigDecimal getCgpa() {
        return cgpa;
    }

    public void setCgpa(BigDecimal cgpa) {
        if (cgpa != null) {
            if (cgpa.compareTo(BigDecimal.ZERO) < 0 || cgpa.compareTo(new BigDecimal("10.00")) > 0) {
                throw new IllegalArgumentException("CGPA must be between 0.00 and 10.00");
            }
            this.cgpa = cgpa;
        } else {
            this.cgpa = BigDecimal.ZERO;
        }
    }

    public String getMentorName() {
        return mentorName;
    }

    public void setMentorName(String mentorName) {
        this.mentorName = mentorName != null ? mentorName.trim() : null;
    }

    public String getAvatarColor() {
        return avatarColor;
    }

    public void setAvatarColor(String avatarColor) {
        this.avatarColor = avatarColor != null ? avatarColor.trim() : "#3B82F6";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Student student)) return false;
        if (!super.equals(o)) return false;
        return Objects.equals(registerNumber, student.registerNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), registerNumber);
    }

    @Override
    public String toString() {
        return "Student{" +
                "studentId=" + studentId +
                ", registerNumber='" + registerNumber + '\'' +
                ", fullName='" + fullName + '\'' +
                ", department='" + department + '\'' +
                ", yearOfStudy=" + yearOfStudy +
                ", section='" + section + '\'' +
                ", cgpa=" + cgpa +
                '}';
    }
}
