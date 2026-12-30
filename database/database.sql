-- Student Consultation Booking System (SCBS) - database tables
-- Database.java runs this file every time the system starts. IF NOT EXISTS keeps the old data safe.
-- The SQL works in H2 (used by the system) and in MySQL.
-- To run it by hand in MySQL, first run: CREATE DATABASE scbs, then USE scbs

-- PORTAL DATABASE (simulated Student Portal)
CREATE TABLE IF NOT EXISTS portal_user (
  user_id VARCHAR(20) PRIMARY KEY,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('Student','Lecturer') NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(100) NOT NULL,
  program_department VARCHAR(100)
);
CREATE TABLE IF NOT EXISTS subject (
  subject_code VARCHAR(10) PRIMARY KEY,
  subject_name VARCHAR(100) NOT NULL,
  semester VARCHAR(10) NOT NULL,
  lecturer_id VARCHAR(20) NOT NULL,
  FOREIGN KEY (lecturer_id) REFERENCES portal_user(user_id)
);
CREATE TABLE IF NOT EXISTS enrolment (
  enrolment_id INT AUTO_INCREMENT PRIMARY KEY,
  student_id VARCHAR(20) NOT NULL,
  subject_code VARCHAR(10) NOT NULL,
  semester VARCHAR(10) NOT NULL,
  FOREIGN KEY (student_id) REFERENCES portal_user(user_id),
  FOREIGN KEY (subject_code) REFERENCES subject(subject_code)
);

-- CONSULTATION DATABASE
CREATE TABLE IF NOT EXISTS consultation_slot (
  slot_id INT AUTO_INCREMENT PRIMARY KEY,
  lecturer_id VARCHAR(20) NOT NULL,
  subject_code VARCHAR(10) NOT NULL,
  slot_date DATE NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  status ENUM('Available','Booked','Deleted') NOT NULL DEFAULT 'Available',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (lecturer_id) REFERENCES portal_user(user_id),
  FOREIGN KEY (subject_code) REFERENCES subject(subject_code)
);
CREATE TABLE IF NOT EXISTS consultation (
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
CREATE TABLE IF NOT EXISTS group_member (
  member_id INT AUTO_INCREMENT PRIMARY KEY,
  consultation_id INT NOT NULL,
  member_name VARCHAR(100) NOT NULL,
  matric_no VARCHAR(20),
  FOREIGN KEY (consultation_id) REFERENCES consultation(consultation_id)
);
CREATE TABLE IF NOT EXISTS notification (
  notification_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id VARCHAR(20) NOT NULL,
  consultation_id INT NOT NULL,
  type ENUM('New','Approved','Rejected','Completed','Cancelled','Reminder') NOT NULL,
  subject VARCHAR(150) NOT NULL,
  message VARCHAR(2000) NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at VARCHAR(16) NOT NULL,
  FOREIGN KEY (user_id) REFERENCES portal_user(user_id),
  FOREIGN KEY (consultation_id) REFERENCES consultation(consultation_id)
);
