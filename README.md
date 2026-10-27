# Blood Bank Management System

A JavaFX desktop application for authentication, donor registration, and administrative queue/stack management.

## Features

- Login with role-based users (Administrator, Doctor, and Staff).
- Donor registration with username, email, password, and blood type validation.
- Dashboard with access to user creation and the administrator panel.
- Deleted-user records, capped at 100 entries, with restore and permanent-removal actions.
- Donor waiting list: LIFO, with individual or bulk processing actions.

## Project layout

```
src/
  Main.java                         Application entry point
  ui/                               Login, dashboard, sign-up, and admin screens
  utils/                            Authentication and data-structure logic
```

`AuthenticationManager` stores users in memory. `DeletedUserQueue` records removed users, and `DonorWaitingListStack` prioritizes the most recently added donor.

## Run the application

Use JDK 20 and a JavaFX SDK. In IntelliJ IDEA, set the project SDK to JDK 20, add the JavaFX SDK libraries, and run `Main` with these VM options (replace the path if needed):

```text
--module-path "C:\Program Files\BlueJ\lib\javafx\lib" --add-modules javafx.controls,javafx.graphics
```

From PowerShell:

```powershell
$javafxPath = 'C:\Program Files\BlueJ\lib\javafx\lib'
& 'C:\Program Files\Java\jdk-20\bin\javac.exe' --module-path $javafxPath --add-modules javafx.controls -d out (Get-ChildItem src -Recurse -Filter *.java | ForEach-Object FullName)
& 'C:\Program Files\Java\jdk-20\bin\java.exe' --module-path $javafxPath --add-modules javafx.controls -cp out Main
```

## Test accounts

| Username | Password | Role |
|---|---|---|
| admin | admin123 | Administrator |
| doctor | doctor123 | Doctor |
| staff | staff123 | Staff |

## Validation and operations

- Usernames must be at least three characters and contain only letters, digits, or underscores.
- Passwords must contain at least six characters.
- Email addresses are validated before registration.
- A deleted user can be restored from the deleted-user records.
- Donors are handled from the LIFO waiting list; the newest donor is handled first.

## Notes

This is an in-memory demonstration application. Before production use, add persistence, password hashing, authorization checks, and audit logging.
