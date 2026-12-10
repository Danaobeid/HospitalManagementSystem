# Hospital Management System

A desktop application for managing a hospital's departments, doctors, patients, appointments,
medical records and user accounts. Built with Java, JavaFX, JDBC and MySQL/MariaDB.

## Setup
1. Start **MySQL** in the XAMPP Control Panel.
2. Run the course script to create `HospitalDB` with its five tables. It drops any existing copy, so run it only once.
3. Run `sql/users_table.sql` to add the Users table.
4. Set the connection as environment variables (in IntelliJ: Run > Edit Configurations).
   No database credentials are stored in the code.

   | Variable | Example |
   |---|---|
   | `HOSPITAL_DB_URL` | `jdbc:mysql://localhost:3306/HospitalDB` |
   | `HOSPITAL_DB_USER` | `root` |
   | `HOSPITAL_DB_PASSWORD` | leave out if there is none |

5. Run `tools/SeedPasswords` once, with the same variables, to set the demo passwords listed in that file.
6. Run `HelloApplication`.

## Roles
| | Administrator | Receptionist | Doctor |
|---|---|---|---|
| Departments | Full | View, search | No access |
| Doctors | Full | View, search | No access |
| Patients | Full | Add, edit, search | View, search (no contact details) |
| Appointments | Full | Create, edit, search, change status | View own |
| Medical records | View, search | No access | Own records only: view, create, edit, search |
| User accounts | Full | No access | No access |

Permissions are enforced in the data layer, so hiding a button is never the only protection.

## Code structure
| Package | Purpose |
|---|---|
| `ui` | JavaFX screens |
| `dao` | SQL, database rules and permission checks |
| `service` | Validation and patient rules |
| `security` | Login, session, roles and password hashing |
| `model` | Data classes |
| `database` | The database connection |

## Changes to the course database
- New **Users** table (`sql/users_table.sql`).
- `Users.DoctorID` links a doctor's login to their doctor record, so the application knows which
  appointments belong to them.
- None of the five original tables was changed.

## Libraries
| Library | Purpose |
|---|---|
| JavaFX | User interface |
| MySQL Connector/J | JDBC driver |
| Protobuf | Pins the version MySQL Connector/J uses |
| jBCrypt | Password hashing |
| JUnit | Included for testing; not part of the running application |
| Inter (font) | Interface typeface, SIL Open Font License |

## Rules and validation
In `src/main/java/org/example/hospitalmanagementsystem/docs/`:
- `part-patients.md`
- `departments-appointments.md`
- `doctors-records-users.md`
- `users-doctor-link.md`
