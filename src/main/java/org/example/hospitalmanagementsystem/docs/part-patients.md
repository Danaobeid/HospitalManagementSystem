# Patient management

## Files
PatientDao (SQL), PatientService (validation and permissions), PatientView (JavaFX screen), Patient (model).

## Features
- View and search patients by ID or name (search runs in SQL, not on the displayed table).
- Add and edit patients: Administrator and Receptionist.
- Delete patients: Administrator only, with a confirmation dialog.
- Doctors can view and search patients only (read-only form).

## Permissions
| Action | Administrator | Receptionist | Doctor |
|---|---|---|---|
| View / search | Yes | Yes | Yes (care information only) |
| Add / edit | Yes | Yes | No |
| Delete | Yes | No | No |

## Decisions
- Doctors see only the information needed for care: ID, name, date of birth, gender and blood type.
  Phone, email and address are removed in PatientService before the data reaches the screen,
  and the matching columns and fields are not shown in PatientView.
- An empty email is stored as NULL, because the Email column is UNIQUE and NULL values do not conflict.
- Search matches the exact ID or part of the first name, last name or full name.

## Rules and validation
- First name, last name, date of birth and gender are required.
- First and last name: maximum 50 characters.
- Date of birth cannot be in the future.
- Gender and blood type use the same fixed values as the database ENUMs.
- Email (optional): valid format, maximum 120 characters, unique.
- Phone (optional): digits, +, - and spaces only, 5 to 25 characters.
- Address (optional): maximum 255 characters.
- Application validation does not replace the database constraints, which stay in place.

## Database rules handled
- Deleting a patient with appointments or medical records is blocked by ON DELETE RESTRICT.
  The application shows a clear message instead of crashing.
- A duplicate email is rejected by the UNIQUE constraint and shown as a clear message.

## Security
- Permissions are checked in PatientService with Authorization.requireRole, not only by hiding buttons.
- All SQL uses PreparedStatement and JDBC resources are closed with try-with-resources.
- Database errors show a general message to the user and the details are printed to the console only.

## Tests
| # | Scenario | Role | Expected | Actual |
|---|---|---|---|---|
| 1 | Search by ID (5) | Administrator | Only patient 5 | Passed. One row: patient 5 (Samer Salem). |
| 2 | Search by part of a name (kha) | Administrator | Matching patients | Passed. Mariam Khalil and Khaled Haddad were returned. |
| 3 | Add a valid patient | Administrator | Success message, patient in table | Passed. "Patient added successfully." Patient 21 appeared in the table and in the database. |
| 4 | Add with missing first name | Administrator | Clear error, nothing saved | Passed. "First name and last name are required." Nothing was saved. |
| 5 | Add with future date of birth | Administrator | Clear error | Passed. "Date of birth cannot be in the future." |
| 6 | Add with invalid email (abc) | Administrator | Email format error | Passed. "Email format is not valid (example: name@example.com)." |
| 7 | Add with an existing email | Administrator | "Email already used" message | Passed. "This email is already used by another patient." |
| 8 | Add with an invalid phone (abc) | Administrator | Phone format error | Passed. "Phone may contain digits, +, - and spaces only (5 to 25 characters)." |
| 9 | Edit patient 21 | Administrator | Success message, table updated | Passed. "Patient updated successfully." The new name appeared in the table. |
| 10 | Delete patient 1 (has appointments) | Administrator | Delete blocked with a clear message | Passed. "This patient cannot be deleted because appointments or medical records refer to them." The patient stayed in the table. |
| 11 | Delete patient 21 (new patient) | Administrator | Confirmation, then deleted | Passed. A confirmation dialog appeared, then "Patient deleted." and the row disappeared. |
| 12 | Open patients screen, add and edit | Receptionist | No Delete button; add and edit work | Passed. Delete button was not shown; add and edit worked. |
| 13 | Open patients screen | Doctor | View only, no phone, email or address | Passed. Phone and email columns and the phone, email and address fields were hidden; no Add, Update or Delete buttons; "View only." was shown. |