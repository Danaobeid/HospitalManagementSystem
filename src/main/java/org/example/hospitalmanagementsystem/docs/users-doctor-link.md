# Linking user accounts to doctors

The `Users.DoctorID` column links a login account to a doctor through
a foreign key referencing `Doctor.DoctorID`.

The column is nullable so Administrator and Receptionist accounts can
leave it empty. Its unique constraint allows each doctor to be linked
to at most one user account.

When a Doctor signs in, the application should use the linked DoctorID
to identify that doctor's appointments.
In the local test database, the doctor1 account is linked to DoctorID 1.