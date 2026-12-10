# Gym Management Application

Java 21, JavaFX, and MySQL application.

## Requirements

- JDK 21
- MySQL Server 8.0.16 or later
- Maven
- MySQL Workbench is optional but useful for creating and inspecting the database

## Prepare a local test database

1. In MySQL Workbench, open `src/main/resources/db/schema.sql`.
2. In the Workbench editor only, change the database name in the first `CREATE DATABASE` and `USE` statements from `gym_management` to `gym_management_test`.
3. Execute the script. It creates the tables; it does not delete existing databases or data. The MySQL account must be allowed to create databases and tables.

The script defines a fresh schema; it does not migrate tables created from an older version. Existing databases need a schema migration before using the updated equipment and personnel repositories. Do not drop or overwrite a database containing data.

Do not save database passwords in this repository. Use a MySQL account configured on your own computer.

## Run the application (PowerShell)

Open PowerShell in the cloned repository folder and set the connection variables. Replace the username with your local MySQL username; enter the password only at the hidden prompt:

```powershell
$env:GYM_DB_URL = "jdbc:mysql://127.0.0.1:3306/gym_management_test"
$env:GYM_DB_USER = "your_mysql_user"
$secure = Read-Host "MySQL password" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $env:GYM_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
}
mvn javafx:run
```

Keep the same PowerShell window open while running the app. Use the demo login buttons on the login screen; demo logins are not stored in MySQL.

## Tests

Run unit tests:

```powershell
mvn test
```

Run JDBC integration tests after setting `GYM_DB_URL`, `GYM_DB_USER`, and `GYM_DB_PASSWORD` as above:

```powershell
$env:GYM_DB_URL = "jdbc:mysql://127.0.0.1:3306/gym_management_test"
mvn "-Dgym.db.integration=true" test
```

Integration tests only write to `gym_management_test`. They create randomized test records and do not clean them up.

## Current database-backed features

Members, memberships with matching payments, membership enable/disable, payment history, check-ins, Equipment, and Personnel use MySQL-backed services. The owner dashboard derives membership expiry alerts from database records. The Equipment screen shows routine-maintenance status, allows completion records to be entered, and displays maintenance history. Equipment maintenance alerts are shown in the Equipment screen; they are not included on the owner dashboard.
