-- Run once on HospitalDB. Skip step 1 if Users already has a DoctorID column.
-- Do NOT re-run the course script afterwards: it drops the whole database.
USE HospitalDB;

-- 1. Link a login account to a doctor record
ALTER TABLE Users
  ADD COLUMN DoctorID INT NULL UNIQUE,
  ADD CONSTRAINT fk_users_doctor FOREIGN KEY (DoctorID)
      REFERENCES Doctor(DoctorID) ON UPDATE CASCADE ON DELETE RESTRICT;

-- 2. The demo account doctor1 is Dr. Ahmad Khalil (DoctorID 1)
UPDATE Users SET DoctorID = 1 WHERE Username = 'doctor1';
