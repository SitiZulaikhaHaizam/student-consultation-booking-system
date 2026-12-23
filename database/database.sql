-- Student Consultation Booking System (SCBS) - database design (MySQL)
-- NOTE: Working System Version 1 keeps data in memory (Java collections).
-- This script is the relational design (from the ER diagram) planned for Version 2.
CREATE DATABASE IF NOT EXISTS scbs;
USE scbs;

-- PORTAL DATABASE (simulated Student Portal)
CREATE TABLE portal_user (
  user_id VARCHAR(20) PRIMARY KEY,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('Student','Lecturer') NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(100) NOT NULL,
  program_department VARCHAR(100)
);
CREATE TABLE subject (
  subject_code VARCHAR(10) PRIMARY KEY,
  subject_name VARCHAR(100) NOT NULL,
  semester VARCHAR(10) NOT NULL,
  lecturer_id VARCHAR(20) NOT NULL,
  FOREIGN KEY (lecturer_id) REFERENCES portal_user(user_id)
);
CREATE TABLE enrolment (
  enrolment_id INT AUTO_INCREMENT PRIMARY KEY,
  student_id VARCHAR(20) NOT NULL,
  subject_code VARCHAR(10) NOT NULL,
  semester VARCHAR(10) NOT NULL,
  FOREIGN KEY (student_id) REFERENCES portal_user(user_id),
  FOREIGN KEY (subject_code) REFERENCES subject(subject_code)
);

-- CONSULTATION DATABASE
CREATE TABLE consultation_slot (
  slot_id INT AUTO_INCREMENT PRIMARY KEY,
  lecturer_id VARCHAR(20) NOT NULL,
  subject_code VARCHAR(10) NOT NULL,
  slot_date DATE NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  status ENUM('Available','Booked') NOT NULL DEFAULT 'Available',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (lecturer_id) REFERENCES portal_user(user_id),
  FOREIGN KEY (subject_code) REFERENCES subject(subject_code)
);
CREATE TABLE consultation (
  consultation_id INT AUTO_INCREMENT PRIMARY KEY,
  slot_id INT NOT NULL,
  student_id VARCHAR(20) NOT NULL,
  lecturer_id VARCHAR(20) NOT NULL,
  subject_code VARCHAR(10) NOT NULL,
  consultation_type ENUM('FaceToFace','Online') NOT NULL,
  group_mode ENUM('Individual','Group') NOT NULL,
  topic VARCHAR(255) NOT NULL,
  status ENUM('Pending','Approved','Rejected','Completed','Cancelled') NOT NULL DEFAULT 'Pending',
  location VARCHAR(255),
  meeting_link VARCHAR(255),
  rejection_reason VARCHAR(255),
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (slot_id) REFERENCES consultation_slot(slot_id),
  FOREIGN KEY (student_id) REFERENCES portal_user(user_id),
  FOREIGN KEY (lecturer_id) REFERENCES portal_user(user_id),
  FOREIGN KEY (subject_code) REFERENCES subject(subject_code)
);
CREATE TABLE group_member (
  member_id INT AUTO_INCREMENT PRIMARY KEY,
  consultation_id INT NOT NULL,
  member_name VARCHAR(100) NOT NULL,
  matric_no VARCHAR(20),
  FOREIGN KEY (consultation_id) REFERENCES consultation(consultation_id)
);

-- Booking without double booking (transaction + row lock, as in the sequence diagram)
-- START TRANSACTION;
--   SELECT status FROM consultation_slot WHERE slot_id = ? FOR UPDATE;
--   -- if status = 'Available':
--   INSERT INTO consultation (slot_id, student_id, lecturer_id, subject_code, consultation_type, group_mode, topic) VALUES (...);
--   UPDATE consultation_slot SET status = 'Booked' WHERE slot_id = ?;
-- COMMIT;   -- otherwise ROLLBACK and show "This consultation slot is no longer available."
