# Departments and appointments

## Permissions
Checked in DepartmentDao and AppointmentDao with `Authorization.requireRole`, not only by hiding buttons.

| Action | Administrator | Receptionist | Doctor |
|---|---|---|---|
| View / search departments | Yes | Yes | No |
| Add / edit / delete departments | Yes | No | No |
| View / search appointments | All | All | Own appointments only |
| Create / edit appointments, change status | Yes | Yes | No |
| Delete appointments | Yes | No | No |

## Department rules
- Name is required and unique, maximum 100 characters. Location is optional, maximum 100 characters.
- Phone is optional: 6-25 digits, spaces, + or -.
- A department that still has doctors cannot be deleted.

## Appointment rules
- Patient, doctor, date and time are required. Reason is optional, maximum 255 characters.
- A new appointment is Scheduled and must be in the future.
- When the date or time is changed, the new one must also be in the future.
- A future appointment cannot be marked Completed.
- A doctor cannot have two appointments at the same date and time, unless one is Cancelled.
- The status is one of Scheduled, Completed or Cancelled.

## Appointments that have a medical record
- Patient, doctor and date are locked.
- The status must be Completed.
- The appointment cannot be deleted. The application explains why instead of crashing.

## Search
Appointments can be searched by patient (ID or name), doctor (ID or name), date and status.
Every search runs in the database.
