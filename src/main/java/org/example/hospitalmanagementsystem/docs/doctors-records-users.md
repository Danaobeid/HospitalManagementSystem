# Doctors, medical records and user accounts

## Files
| Module | Data access | Screen | Model |
|---|---|---|---|
| Doctors | DoctorDao | DoctorView | Doctor |
| Medical records | MedicalRecordDao | MedicalRecordView | MedicalRecord |
| User accounts | UserDao | UserView, PasswordDialogs | UserAccount |

Shared: `service/Input` (validation) and `ui/Navigator` (opening related screens).

## Permissions
Every DAO method checks the role with `Authorization.requireRole`. Hiding menus and buttons is only for convenience.

| Action | Administrator | Receptionist | Doctor |
|---|---|---|---|
| View / search doctors | Yes | Yes | No |
| Add / edit / delete doctors | Yes | No | No |
| View / search medical records | All | No | Own records only |
| Create / edit medical records | No | No | Own appointments only |
| Delete medical records | No | No | No |
| Manage user accounts | Yes | No | No |
| Change own password | Yes | Yes | Yes |

Receptionists see only Yes/No for "Medical record" in the appointments table. It explains why an
appointment is locked, and shows no medical content.

## Links between screens
- Department -> its doctors
- Doctor -> their appointments
- Patient -> their appointments, and their medical history (administrator; a doctor sees only the records they wrote)
- Appointment -> its medical record (administrator and doctor), or a new one if it has none (doctor)

## Medical record rules
- Only the treating doctor writes or edits a record. The administrator can only view it. Nobody can delete one.
- A doctor sees only their own records, even when a patient also visits other doctors.
- Patient and doctor are copied from the appointment, so the three references always agree.
- One record per appointment (also enforced by the UNIQUE key on AppointmentID).
- The appointment must already have started and must not be cancelled.
- The record date must be between the appointment date and today.
- Symptoms and diagnosis are required. Each text field: maximum 5000 characters.
- Creating a record marks the appointment Completed, in the same transaction.

## Doctor rules
- First name, last name, specialization and department are required.
- Email (optional): valid format, unique. Phone (optional): 6-25 digits, spaces, + or -.
- A doctor with appointments, medical records or a user account cannot be deleted.

## User account rules
- Username: 3-50 letters, digits, dots, underscores or hyphens; unique.
- Password: 8-72 characters with at least one letter and one digit. Stored as a BCrypt hash.
  No screen ever receives the hash.
- A Doctor account must be linked to a doctor; each doctor has at most one account.
- Administrators cannot deactivate themselves or change their own role, so one always remains.
- Resetting a password gives a random temporary one, shown once. The user can change it after login.

## Database
`sql/users_table.sql` creates the Users table. No existing table was changed.
