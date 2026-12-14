# Gym Management Application

Java 21, JavaFX, and MySQL application.

## Requirements

- JDK 21
- MySQL Server 8.0.16 or later
- Maven
- Internet access the first time Maven downloads project dependencies
- MySQL Workbench is recommended for the one-time database setup

## One-time database setup

1. Start MySQL Server.
2. In MySQL Workbench, connect with your local MySQL administrator account (often `root`) and open `src/main/resources/db/schema.sql`.
3. Execute the script once. It creates the `gym_management` database and tables. It does not insert demo records.

This is for a fresh database. Do not rerun the script against an existing database or use it to upgrade older tables. It does not delete existing data, but existing tables will prevent the script from completing. Do not run it against a shared or production database.

## Run the application on Windows

Open PowerShell in the cloned repository folder—the folder containing `pom.xml`. Set the database URL and your local MySQL administrator username. Using a local administrator account avoids extra MySQL `GRANT` setup for this class demo; do not use this configuration for a deployed or shared server.

```powershell
$env:GYM_DB_URL = "jdbc:mysql://127.0.0.1:3306/gym_management"
$env:GYM_DB_USER = "root" # Replace if your local MySQL administrator uses another username
$secure = Read-Host "MySQL password" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $env:GYM_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
}
mvn javafx:run
```

Keep the same PowerShell window open while running the app; the database variables are set only for that window. Use the Owner or Staff demo login button. Login accounts are not stored in MySQL. The database starts empty, so add the records you want to demonstrate through the app.

Never commit database passwords or share administrator credentials. Each teammate should use their own local MySQL installation and database.

## Tests

Run unit tests:

```powershell
mvn test
```

JDBC integration tests are optional. They write randomized records to `gym_management_test` and do not clean them up. To prepare that separate, fresh test database, open `schema.sql` in Workbench, change both occurrences of `gym_management` in the `CREATE DATABASE` and `USE` statements to `gym_management_test` in the editor only, then execute the script once. Do not run these tests against `gym_management` or a shared database.

In PowerShell, point the app to the test database and run the integration tests:

```powershell
$env:GYM_DB_URL = "jdbc:mysql://127.0.0.1:3306/gym_management_test"
mvn "-Dgym.db.integration=true" test
```

Use your local MySQL administrator username and password in the same PowerShell window as described above.

## Current database-backed features

Members, memberships with matching payments, membership enable/disable, payment history, check-ins, Equipment, and Personnel use MySQL-backed services. The owner dashboard derives membership expiry alerts from database records. The Equipment screen shows routine-maintenance status, allows completion records to be entered, and displays maintenance history. Equipment maintenance alerts are shown in the Equipment screen, not on the owner dashboard.
