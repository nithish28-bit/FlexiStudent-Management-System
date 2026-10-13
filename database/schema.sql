-- =====================================================================
-- FlexiStudent Management System — Database Schema
-- Dynamic Student Information & Response Management System
-- Normalized 3NF Schema supporting Multi-field Requests & Composite Submissions
-- =====================================================================

CREATE DATABASE IF NOT EXISTS dynamic_student_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE dynamic_student_db;

-- ---------------------------------------------------------------------
-- Table 1: app_users
-- Authentication credentials, roles, and account security
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS app_users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'STUDENT') NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_role (role),
    INDEX idx_user_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- Table 2: students
-- Student profiles (1:1 with app_users where role='STUDENT')
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS students (
    student_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    register_number VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    department VARCHAR(50) NOT NULL,
    year_of_study INT NOT NULL,
    section VARCHAR(10) NULL,
    phone_number VARCHAR(20) NULL,
    cgpa DECIMAL(3, 2) NOT NULL DEFAULT 0.00,
    mentor_name VARCHAR(100) NULL,
    avatar_color VARCHAR(20) NOT NULL DEFAULT '#3B82F6',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) 
        REFERENCES app_users(user_id) ON DELETE CASCADE,
    INDEX idx_student_dept_year (department, year_of_study),
    INDEX idx_student_reg (register_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- Table 3: information_requests
-- Administrative request envelope (parent form container)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS information_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT NULL,
    department VARCHAR(50) NOT NULL DEFAULT 'All',
    academic_year VARCHAR(20) NOT NULL DEFAULT 'All',
    target_group VARCHAR(50) NOT NULL DEFAULT 'All Students',
    category VARCHAR(50) NOT NULL DEFAULT 'General',
    deadline DATETIME NOT NULL,
    status ENUM('Draft', 'Published', 'Closed') NOT NULL DEFAULT 'Draft',
    created_by INT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_inforeq_creator FOREIGN KEY (created_by)
        REFERENCES app_users(user_id) ON DELETE RESTRICT,
    INDEX idx_inforeq_status (status),
    INDEX idx_inforeq_deadline (deadline),
    INDEX idx_inforeq_dept (department)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- Table 4: dynamic_fields
-- Dynamic form field definitions (1 Request -> N Dynamic Fields)
-- Supports field types: text, textarea, number, email, date, url, select
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dynamic_fields (
    field_id INT AUTO_INCREMENT PRIMARY KEY,
    request_id INT NOT NULL,
    field_name VARCHAR(50) NOT NULL,
    field_label VARCHAR(255) NOT NULL,
    field_type ENUM('text', 'textarea', 'number', 'email', 'date', 'url', 'select') NOT NULL,
    placeholder VARCHAR(255) NULL,
    is_required BOOLEAN NOT NULL DEFAULT TRUE,
    options_json TEXT NULL,
    help_text VARCHAR(255) NULL,
    display_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dynfields_request FOREIGN KEY (request_id)
        REFERENCES information_requests(request_id) ON DELETE CASCADE,
    INDEX idx_dynfields_req_order (request_id, display_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- Table 5: student_submissions
-- Form assignment & submission envelope per student
-- (1 Request + 1 Student -> 1 Submission Envelope)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student_submissions (
    submission_id INT AUTO_INCREMENT PRIMARY KEY,
    request_id INT NOT NULL,
    student_id INT NOT NULL,
    status ENUM('Pending', 'Completed', 'Overdue') NOT NULL DEFAULT 'Pending',
    assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at DATETIME NULL,
    receipt_id VARCHAR(50) UNIQUE NULL,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_at DATETIME NULL,
    verified_by INT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_sub_request FOREIGN KEY (request_id)
        REFERENCES information_requests(request_id) ON DELETE CASCADE,
    CONSTRAINT fk_sub_student FOREIGN KEY (student_id)
        REFERENCES students(student_id) ON DELETE CASCADE,
    CONSTRAINT fk_sub_verifier FOREIGN KEY (verified_by)
        REFERENCES app_users(user_id) ON DELETE SET NULL,
    UNIQUE KEY uq_request_student (request_id, student_id),
    INDEX idx_sub_status (status),
    INDEX idx_sub_student_status (student_id, status),
    INDEX idx_sub_receipt (receipt_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- Table 6: student_submission_answers
-- Granular responses for each dynamic field in a student's submission
-- (1 Submission -> N Field Answers)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student_submission_answers (
    answer_id INT AUTO_INCREMENT PRIMARY KEY,
    submission_id INT NOT NULL,
    field_id INT NOT NULL,
    response_value LONGTEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ans_submission FOREIGN KEY (submission_id)
        REFERENCES student_submissions(submission_id) ON DELETE CASCADE,
    CONSTRAINT fk_ans_field FOREIGN KEY (field_id)
        REFERENCES dynamic_fields(field_id) ON DELETE CASCADE,
    UNIQUE KEY uq_submission_field (submission_id, field_id),
    INDEX idx_ans_field (field_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- Table 7: audit_logs
-- Administrative and operational audit trail
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id INT NULL,
    details TEXT NULL,
    ip_address VARCHAR(45) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id)
        REFERENCES app_users(user_id) ON DELETE SET NULL,
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_action (action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
