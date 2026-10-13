-- =====================================================================
-- FlexiStudent Management System — Seed Demo Data
-- Matches the frontend mockup data with hashed credentials
-- Default credentials:
--   Admin:   username='admin',   password='admin123'
--   Student: username='21cs001', password='student123' (and all student reg numbers lowercase)
-- =====================================================================

USE dynamic_student_db;

-- ---------------------------------------------------------------------
-- 1. App Users (Admin + 8 Students)
-- Hash: $2a$12$r2x.5GOediaMSUDE4w31COTVOCAJoMCrKutApwui9z6nU47QUr67G (admin123)
-- Hash: $2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6 (student123)
-- ---------------------------------------------------------------------
INSERT INTO app_users (user_id, username, password_hash, role, email) VALUES
(1, 'admin',   '$2a$12$r2x.5GOediaMSUDE4w31COTVOCAJoMCrKutApwui9z6nU47QUr67G', 'ADMIN',   'admin@college.edu'),
(2, '21cs001', '$2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6', 'STUDENT', 'aarav.sharma@college.edu'),
(3, '21cs015', '$2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6', 'STUDENT', 'ananya.iyer@college.edu'),
(4, '21ec008', '$2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6', 'STUDENT', 'rohan.verma@college.edu'),
(5, '22me022', '$2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6', 'STUDENT', 'priya.patel@college.edu'),
(6, '22cs045', '$2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6', 'STUDENT', 'vikram.singh@college.edu'),
(7, '23it012', '$2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6', 'STUDENT', 'sneha.k@college.edu'),
(8, '23ee005', '$2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6', 'STUDENT', 'aditya.nair@college.edu'),
(9, '24cs089', '$2a$12$XYwS5ZukqPjzX9oXjUyYM.jn267Xt7ZNfDdDD3qaek3BPQqkGpmj6', 'STUDENT', 'meera.reddy@college.edu')
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

-- ---------------------------------------------------------------------
-- 2. Students Profiles
-- ---------------------------------------------------------------------
INSERT INTO students (student_id, user_id, register_number, full_name, department, year_of_study, section, phone_number, cgpa, mentor_name, avatar_color) VALUES
(1, 2, '21CS001', 'Aarav Sharma',   'CSE',  4, 'A', '+91 98765 43210', 8.92, 'Dr. K. Ramanathan', '#3B82F6'),
(2, 3, '21CS015', 'Ananya Iyer',    'CSE',  4, 'A', '+91 98765 43211', 9.45, 'Dr. K. Ramanathan', '#8B5CF6'),
(3, 4, '21EC008', 'Rohan Verma',    'ECE',  4, 'B', '+91 98765 43212', 7.80, 'Dr. S. Malathi',    '#10B981'),
(4, 5, '22ME022', 'Priya Patel',    'MECH', 3, 'A', '+91 98765 43213', 8.15, 'Prof. M. Suresh',   '#F59E0B'),
(5, 6, '22CS045', 'Vikram Singh',   'CSE',  3, 'B', '+91 98765 43214', 6.95, 'Dr. N. Venkatesh',  '#EF4444'),
(6, 7, '23IT012', 'Sneha Kulkarni', 'IT',   2, 'A', '+91 98765 43215', 8.70, 'Dr. P. Geetha',     '#06B6D4'),
(7, 8, '23EE005', 'Aditya Nair',    'EEE',  2, 'A', '+91 98765 43216', 7.40, 'Prof. R. Chandran', '#EC4899'),
(8, 9, '24CS089', 'Meera Reddy',    'CSE',  1, 'C', '+91 98765 43217', 8.50, 'Dr. A. Bharathi',   '#6366F1')
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

-- ---------------------------------------------------------------------
-- 3. Information Requests
-- ---------------------------------------------------------------------
INSERT INTO information_requests (request_id, title, description, department, academic_year, target_group, category, deadline, status, created_by) VALUES
(1, 'Hostel Room Allocation Form', 'Submit your room and mess preferences for the upcoming academic semester.', 'All', '2025-2026', 'Hostellers', 'Hostel', '2026-10-25 23:59:59', 'Published', 1),
(2, 'Parent Contact Information Update', 'Annual update of primary parent/guardian contact and residential details for emergency records.', 'All', '2025-2026', 'All Students', 'Academic', '2026-10-30 23:59:59', 'Published', 1),
(3, 'Internship NOC Application', 'Mandatory No Objection Certificate application for pre-placement winter internships.', 'CSE', '2025-2026', '4th Year', 'Placement', '2026-11-05 23:59:59', 'Published', 1),
(4, 'Annual Sports Day Registration', 'Select track and field sports events you wish to participate in.', 'All', '2025-2026', 'All Students', 'General', '2026-11-15 23:59:59', 'Published', 1),
(5, 'Library Card Renewal & Due Clearance', 'Clear all pending book dues and renew membership for next term.', 'All', '2024-2025', 'All Students', 'Academic', '2025-05-10 17:00:00', 'Closed', 1)
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

-- ---------------------------------------------------------------------
-- 4. Dynamic Fields (Multi-field definitions per Request)
-- ---------------------------------------------------------------------
-- Request 1: Hostel Room Allocation Form
INSERT INTO dynamic_fields (field_id, request_id, field_name, field_label, field_type, placeholder, is_required, options_json, help_text, display_order) VALUES
(1, 1, 'room_type', 'Room Type Preference', 'select', NULL, TRUE, '["Single Occupancy AC", "Double Occupancy Non-AC", "Triple Occupancy Non-AC"]', 'Single occupancy has an additional fee of Rs. 15,000/sem', 1),
(2, 1, 'mess_type', 'Mess Food Type', 'select', NULL, TRUE, '["Vegetarian", "Non-Vegetarian", "Special Jain Food"]', 'Select dietary preference', 2),
(3, 1, 'emergency_contact_name', 'Emergency Contact Person', 'text', 'e.g., Ramesh Sharma (Father)', TRUE, NULL, 'Name and relation of primary contact', 3),
(4, 1, 'emergency_contact_phone', 'Emergency Contact Phone Number', 'text', 'e.g., +91 98765 00000', TRUE, NULL, 'Must be a 10-digit mobile number', 4),

-- Request 2: Parent Contact Information Update
(5, 2, 'father_name', 'Father Full Name', 'text', 'Enter father\'s name', TRUE, NULL, 'As recorded in government ID', 1),
(6, 2, 'father_phone', 'Father Mobile Phone', 'text', '+91 98765 11111', TRUE, NULL, 'Primary mobile number', 2),
(7, 2, 'father_occupation', 'Father Occupation', 'text', 'e.g., Software Architect', FALSE, NULL, NULL, 3),
(8, 2, 'mother_name', 'Mother Full Name', 'text', 'Enter mother\'s name', TRUE, NULL, 'As recorded in government ID', 4),
(9, 2, 'mother_phone', 'Mother Mobile Phone', 'text', '+91 98765 22222', TRUE, NULL, 'Emergency contact number', 5),
(10, 2, 'residential_address', 'Permanent Residential Address', 'textarea', 'Street address, city, state, pincode', TRUE, NULL, 'Include landmark and PIN code', 6),

-- Request 3: Internship NOC Application
(11, 3, 'company_name', 'Internship Company Name', 'text', 'e.g., Google India Pvt Ltd', TRUE, NULL, 'Company offering internship', 1),
(12, 3, 'internship_role', 'Designation / Role', 'text', 'e.g., Software Engineer Intern', TRUE, NULL, 'Role title', 2),
(13, 3, 'start_date', 'Internship Start Date', 'date', NULL, TRUE, NULL, 'Date when internship commences', 3),
(14, 3, 'end_date', 'Internship End Date', 'date', NULL, TRUE, NULL, 'Expected completion date', 4),
(15, 3, 'stipend_amount', 'Monthly Stipend (INR)', 'number', 'e.g., 45000', FALSE, NULL, 'Enter 0 if unpaid', 5),
(16, 3, 'offer_letter_url', 'Offer Letter Cloud Link', 'url', 'https://drive.google.com/...', TRUE, NULL, 'Publicly viewable link or Google Drive URL', 6),

-- Request 4: Annual Sports Day Registration
(17, 4, 'primary_event', 'Selected Event', 'select', NULL, TRUE, '["100m Sprint", "400m Relay", "Long Jump", "Badminton Singles", "Table Tennis", "Chess"]', 'Choose one event', 1),
(18, 4, 'tshirt_size', 'Official Jersey Size', 'select', NULL, TRUE, '["S", "M", "L", "XL", "XXL"]', 'T-shirt for sports day', 2),
(19, 4, 'blood_group', 'Blood Group', 'select', NULL, TRUE, '["A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"]', 'Required for medical team', 3),

-- Request 5: Library Card Renewal
(20, 5, 'library_card_no', 'Existing Library Card ID', 'text', 'e.g., LIB-2023-890', TRUE, NULL, 'Found on backside of ID card', 1),
(21, 5, 'due_books_count', 'Number of Books Currently Checked Out', 'number', '0', TRUE, NULL, 'Must return all books before renewal', 2)
ON DUPLICATE KEY UPDATE display_order = VALUES(display_order);

-- ---------------------------------------------------------------------
-- 5. Student Submissions & Assignments
-- ---------------------------------------------------------------------
INSERT INTO student_submissions (submission_id, request_id, student_id, status, assigned_at, submitted_at, receipt_id, is_verified, verified_at, verified_by) VALUES
-- Student 1 (Aarav Sharma) assignments:
(1, 1, 1, 'Completed', '2026-10-01 09:00:00', '2026-10-02 14:30:00', 'RCP-20261002-A1B2', TRUE, '2026-10-03 10:00:00', 1),
(2, 2, 1, 'Completed', '2026-10-01 09:00:00', '2026-10-05 11:15:00', 'RCP-20261005-C3D4', TRUE, '2026-10-06 09:30:00', 1),
(3, 3, 1, 'Pending',   '2026-10-01 09:00:00', NULL,                  NULL,                FALSE, NULL, NULL),
(4, 4, 1, 'Pending',   '2026-10-01 09:00:00', NULL,                  NULL,                FALSE, NULL, NULL),

-- Student 2 (Ananya Iyer) assignments:
(5, 1, 2, 'Completed', '2026-10-01 09:00:00', '2026-10-03 16:45:00', 'RCP-20261003-E5F6', TRUE, '2026-10-04 11:00:00', 1),
(6, 2, 2, 'Pending',   '2026-10-01 09:00:00', NULL,                  NULL,                FALSE, NULL, NULL),
(7, 3, 2, 'Completed', '2026-10-01 09:00:00', '2026-10-07 10:20:00', 'RCP-20261007-G7H8', FALSE, NULL, NULL),

-- Student 3 (Rohan Verma):
(8, 1, 3, 'Pending',   '2026-10-01 09:00:00', NULL,                  NULL,                FALSE, NULL, NULL),
(9, 2, 3, 'Completed', '2026-10-01 09:00:00', '2026-10-04 15:10:00', 'RCP-20261004-I9J0', TRUE, '2026-10-05 12:00:00', 1),

-- Student 5 (Vikram Singh - overdue demo):
(10, 5, 5, 'Overdue',  '2025-04-15 09:00:00', NULL,                  NULL,                FALSE, NULL, NULL)
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

-- ---------------------------------------------------------------------
-- 6. Student Submission Answers
-- Populated for completed submissions
-- ---------------------------------------------------------------------
INSERT INTO student_submission_answers (submission_id, field_id, response_value) VALUES
-- Answers for Submission 1 (Aarav Sharma -> Hostel Allocation)
(1, 1, 'Double Occupancy Non-AC'),
(1, 2, 'Vegetarian'),
(1, 3, 'Ramesh Sharma (Father)'),
(1, 4, '+91 98765 11111'),

-- Answers for Submission 2 (Aarav Sharma -> Parent Contact Update)
(2, 5, 'Ramesh Sharma'),
(2, 6, '+91 98765 11111'),
(2, 7, 'Senior Engineer, L&T'),
(2, 8, 'Sunita Sharma'),
(2, 9, '+91 98765 22222'),
(2, 10, 'Flat 402, Royal Palms, MG Road, Bengaluru - 560001'),

-- Answers for Submission 5 (Ananya Iyer -> Hostel Allocation)
(5, 1, 'Single Occupancy AC'),
(5, 2, 'Non-Vegetarian'),
(5, 3, 'S. Iyer (Father)'),
(5, 4, '+91 98401 22334'),

-- Answers for Submission 7 (Ananya Iyer -> Internship NOC)
(7, 11, 'Microsoft India R&D'),
(7, 12, 'Software Engineering Intern'),
(7, 13, '2026-12-01'),
(7, 14, '2027-05-31'),
(7, 15, '85000'),
(7, 16, 'https://storage.college.edu/offers/21CS015_MS_Offer.pdf'),

-- Answers for Submission 9 (Rohan Verma -> Parent Contact Update)
(9, 5, 'Vinod Verma'),
(9, 6, '+91 94441 55667'),
(9, 7, 'Businessman'),
(9, 8, 'Rekha Verma'),
(9, 9, '+91 94441 55668'),
(9, 10, '14, Gandhi Street, T. Nagar, Chennai - 600017')
ON DUPLICATE KEY UPDATE response_value = VALUES(response_value);

-- ---------------------------------------------------------------------
-- 7. Audit Logs Demo
-- ---------------------------------------------------------------------
INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address) VALUES
(1, 'PUBLISH_REQUEST', 'information_requests', 1, 'Admin published request: Hostel Room Allocation Form', '127.0.0.1'),
(1, 'PUBLISH_REQUEST', 'information_requests', 2, 'Admin published request: Parent Contact Information Update', '127.0.0.1'),
(1, 'PUBLISH_REQUEST', 'information_requests', 3, 'Admin published request: Internship NOC Application', '127.0.0.1'),
(1, 'VERIFY_SUBMISSION', 'student_submissions', 1, 'Admin verified submission receipt RCP-20261002-A1B2 for student Aarav Sharma', '127.0.0.1');
