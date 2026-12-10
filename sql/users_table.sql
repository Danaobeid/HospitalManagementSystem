-- The Users table added to the course database (project scope, section 3.2).
-- Run once on HospitalDB, after the course script. Safe to re-run: it never drops or overwrites data.
-- If your Users table already existed without a DoctorID column, run add_doctor_link.sql instead.
USE HospitalDB;

CREATE TABLE IF NOT EXISTS Users (
  UserID       INT AUTO_INCREMENT PRIMARY KEY,
  Username     VARCHAR(50)  NOT NULL UNIQUE,
  PasswordHash VARCHAR(255) NOT NULL,              -- BCrypt hash, never plain text
  FullName     VARCHAR(120) NOT NULL,
  Role         ENUM('Administrator', 'Receptionist', 'Doctor') NOT NULL,
  IsActive     TINYINT(1)   NOT NULL DEFAULT 1,
  CreatedAt    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  DoctorID     INT NULL UNIQUE,                    -- only for the Doctor role
  CONSTRAINT fk_users_doctor FOREIGN KEY (DoctorID)
      REFERENCES Doctor(DoctorID) ON UPDATE CASCADE ON DELETE RESTRICT
);

-- Demo accounts. They cannot log in until tools/SeedPasswords.java has stored real password hashes.
INSERT IGNORE INTO Users (Username, PasswordHash, FullName, Role, DoctorID) VALUES
  ('admin',        'not-set', 'System Administrator', 'Administrator', NULL),
  ('receptionist', 'not-set', 'Front Desk',           'Receptionist',  NULL),
  ('doctor1',      'not-set', 'Dr. Ahmad Khalil',     'Doctor',        1);
