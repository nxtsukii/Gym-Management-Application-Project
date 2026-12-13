# Local fictional UI test data

Target: `backend/jdbc-repositories` (schema at `f6473c0`), MySQL 8.0.16 or later.

These are disposable, fictional fixtures for **a local `gym_management_test` database only**. They are not production/demo accounts or a migration. The seed does not modify `schema.sql`, the Java application, or `app_accounts`. It contains no credentials, real personal details, `DELETE`, `TRUNCATE`, or `DROP` statements. The SQL files are test resources and are not packaged as main application resources or executed automatically by Maven.

## 1. Prepare the test database once

1. Start your own local MySQL Server. Stop the gym app and any integration tests while seeding.
2. In MySQL Workbench, connect to **your own local** server. Use a fresh, dedicated `gym_management_test` database for the first run. If it already exists and you know it is your isolated test database for this work with the current JDBC schema, reuse it; otherwise stop and confirm its purpose before seeding. Do **not** rerun the schema against existing tables.
3. If the test database is not present, open `src/main/resources/db/schema.sql` in Workbench. In an unsaved editor copy, change **only** the database name in `CREATE DATABASE IF NOT EXISTS gym_management` and `USE gym_management` to `gym_management_test`. Review the editor copy, then execute it once on your local server. Do not save the modified copy over the repository schema.
4. Confirm the current `personnel` table has `personnel_status`, `staff_shift`, and `trainer_specialty`; `equipment` has maintenance schedule columns; and `equipment_maintenance_history` exists. If the local test schema is older or incompatible, stop and resolve that separately. This seed is not an upgrade script.

Never run these steps against a shared server, `gym_management`, or a production database. If you only have an existing shared/production database, create a separate local test environment first.

## 2. Load the fixtures (PowerShell on Windows)

From the repository root (where `pom.xml` is located), open PowerShell. Use the MySQL **command-line client**, in batch mode, in a fresh connection. Running the whole file in this way stops on any SQL error and rolls back an uncommitted InnoDB transaction when the connection closes. Do not use `--force`, run individual statements, or use a client that continues after SQL errors.

If `mysql.exe` is in PATH:

```powershell
$mysql = (Get-Command mysql.exe -ErrorAction Stop).Source
```

If it is not in PATH, set its actual installation location, for example:

```powershell
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
```

The SQL files and the Vietnamese fixture names use UTF-8. Set the PowerShell pipeline encoding before sending either SQL file to the client. Use `-Encoding UTF8` when reading the file and `--default-character-set=utf8mb4` when connecting to MySQL to preserve Vietnamese accents.

```powershell
$OutputEncoding = [System.Text.UTF8Encoding]::new($false)
```

Change `root` below if your **local** MySQL username is different. `--password` prompts for the password; do not put your password into the script, command, or Git.

```powershell
Get-Content -Raw -Encoding UTF8 -LiteralPath 'src/test/resources/db/test_seed_data.sql' | & $mysql --no-defaults --default-character-set=utf8mb4 --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --password --database=gym_management_test --batch
if ($LASTEXITCODE -ne 0) { throw 'Seed failed; inspect the SQL error before retrying.' }
```

Expected output includes `OK: preflight passed.` and `SEED_OK` with today's date. If you see `SEED_ABORTED`, an `ABORTED:` preflight message, or an SQL error, do not continue as if seeding succeeded. No credentials are supplied by these files.

## 3. Verify the data and rerun

Run the following read-only verification against the same local test database:

```powershell
Get-Content -Raw -Encoding UTF8 -LiteralPath 'src/test/resources/db/verify_test_seed_data.sql' | & $mysql --no-defaults --default-character-set=utf8mb4 --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --password --database=gym_management_test --batch
if ($LASTEXITCODE -ne 0) { throw 'Verification query failed.' }
```

Run the verification immediately after seeding, using the same PowerShell session and calendar date. The first result (`verify_target`) must be `OK`. Each `actual_count` must equal its `expected_count`, and all six violation counts must be zero. The counts are for these fixtures only, not all rows in the database:

| Table | Fixture count |
|---|---:|
| members | 8 |
| memberships | 9 |
| payments | 7 |
| attendance | 7 |
| personnel | 4 |
| equipment | 7 |
| equipment_maintenance_history | 2 |
| Total | 44 |

Before changing records in the UI, run the seed command again and the verification command again. The counts must remain the same. The relative date cases are refreshed each run using the MySQL server session's current date; re-run on another date to refresh them. Keep the app and database session in the same local calendar/time zone for date-boundary tests. All historical visits and maintenance completions precede or equal the seed timestamp.

## 4. UI scenarios

The member and personnel fixtures use fictional Vietnamese display names, and the equipment fixtures use descriptive names without a test-name prefix. Synthetic emails use the reserved `example.test` domain and phone strings are dummy values. Keep all names fictional; do not substitute real personal information. Identify fixtures using their reserved IDs and ownership markers, not a display-name prefix. Let `T` be the seed run's date. Amounts use the schema's whole-number fee units.

### Members, memberships, and payments

| Member / membership ID | Scenario | Period relative to T | Fee / payment | Expected state and alert |
|---|---|---|---|---|
| Phan Lê Trường An / 920001 | Expires in 14 days | T-16 to T+14 | 450000 / 450000 | Active; expiring warning; already checked in today |
| Huỳnh Tài Đức / 920002 | Expires in 15 days | T-15 to T+15 | 500000 / none | Active; no expiry alert; unpaid |
| Đặng Hoàng Thành / 920003 | Expired | T-35 to T-5 | 350000 / 350000 | Expired; overdue alert; historical valid check-in |
| Trần Vinh / 920004 | Disabled | T-20 to T+10 | 400000 / 400000 | Inactive; no expiry alert; check-in rejected |
| Nguyễn Đức Mạnh / 920005 | Zero fee paid | T-10 to T+20 | 0 / 0 | Active; settled by an actual zero-amount payment row |
| Huỳnh Nguyễn Quỳnh Hương / 920006 | Zero fee unpaid | T-11 to T+19 | 0 / none | Active; unpaid because no payment row exists; valid historical visit |
| Bùi Thái Bình / 920007 | Future membership | T+5 to T+35 | 600000 / 600000 | Inactive, not started; no expiry alert |
| Nguyễn Thị Mỹ Hạnh / 920008 | Renewal history | T-65 to T-31 | 300000 / 300000 | Expired historical period; overdue alert |
| Nguyễn Thị Mỹ Hạnh / 920009 | Renewal history | T-30 to T+3 | 450000 / 450000 | Active renewed period; expiring warning |

The renewal periods do not overlap (end dates are inclusive). A member can have one visit per calendar day across all memberships. Seven visits cover current, prior and historical memberships, including one valid visit on an unpaid membership and one check-in today to exercise the duplicate-check-in rejection. The currently implemented creation flow normally creates a matching payment automatically; the two unpaid fixtures intentionally exercise schema-permitted missing-payment states, not an assertion that the current UI offers an unpaid creation flow. Dashboard expectations follow the current 14-day JDBC service, not the older seven-day design note.

### Personnel

| Personnel name / ID | Type | Status | Staff shift | Trainer specialty |
|---|---|---|---|---|
| Nguyễn Đỗ Khánh Trình / 950001 | STAFF | ACTIVE | Morning | NULL |
| Phạm Hữu Hải Nam / 950002 | STAFF | ON_LEAVE | Evening | NULL |
| Tạ Trần Vinh Quang / 950003 | PERSONAL_TRAINER | ACTIVE | NULL | Strength |
| Trần Huỳnh Bảo Ngọc / 950004 | PERSONAL_TRAINER | INACTIVE | NULL | Mobility |

### Equipment

| Equipment name / ID | Schedule / due date | Effective state | Maintenance alert |
|---|---|---|---|
| Treadmill - due in 14 days / 960001 | Scheduled, T+14 | Operating | Yes |
| Bike - due in 15 days / 960002 | Scheduled, T+15 | Operating | No |
| Rower - due today / 960003 | Scheduled, T | Under maintenance (derived from due date) | Yes |
| Cable machine - overdue / 960004 | Scheduled, T-5 | Under maintenance (derived from overdue date) | Yes |
| Leg press - under maintenance / 960005 | Scheduled, T+30 | Explicitly under maintenance | Yes |
| Dumbbell rack - unscheduled / 960006 | Unscheduled; no interval or due date | Operating | No |
| Elliptical - retired / 960007 | Scheduled, T+3; retired | Excluded from active equipment | No |

The treadmill also has two completed maintenance-history records: `Routine inspection.` and `Belt checked and cleaned.` Scheduled fixtures use a 3-month interval; their next dates represent valid schedule overrides. Equipment alerts are on the Equipment screen in this JDBC implementation.

## 5. Point the app at the local test database

Use the project's existing `README.md` PowerShell setup for your **local** username and password environment variables. Before starting the app, set and check the URL:

```powershell
$env:GYM_DB_URL = 'jdbc:mysql://127.0.0.1:3306/gym_management_test'
$env:GYM_DB_URL
mvn javafx:run
```

Use the existing Owner demo login button for the full UI walkthrough, including Personnel, Equipment and the dashboard. The Staff demo login may be used for front-desk checks. The seed does not create any login accounts. Do not run the app against your shared or production database when testing these records.

## 6. How rerun safety works

- Every write is fully qualified as `gym_management_test.<table>` and gated by an exact database-name check, transactional-schema check, foreign-key check, and collision preflight. The script does not switch the database automatically.
- Each fixture has a stable, reserved positive primary key. Members/personnel are identified by exact fixture emails; equipment by exact fixture names; children by their reserved key and expected parent foreign key. The equipment names in the table above are exact ownership markers and must match the names in the collision preflight as well as the inserted rows. Member and personnel display names may be changed without changing their fixture emails. The ranges start at 910001, 920001, 930001, 940001, 950001, 960001, and 970001 respectively. Explicit high IDs can advance the test tables' auto-increment counters; this is intentional and limited to this local test database.
- Upserts update fixture fields and dates in one transaction. Unrelated records are untouched; no broad removal or reset is attempted. A normal rerun refreshes the same 44 fixture rows instead of adding duplicates.
- Treat these fixtures as disposable: editing seeded fields can be overwritten by a refresh. If a fixture ownership marker is changed, a reserved ID is occupied by unrelated data, or the UI creates an additional membership, payment, attendance record or maintenance-history row for a seeded parent, the collision preflight aborts the entire refresh. This prevents silently overwriting or removing that new data or creating overlapping memberships/duplicate visits. Use the local UI to resolve test changes deliberately, or prepare a separate fresh local test environment. Do not disable checks or delete unrelated records to force the script through.
- If the local test database still contains the older prefixed equipment names, the revised script will reject those rows as marker conflicts. Use a fresh, isolated test database initialized with the current schema, or explicitly reconcile only the known fixture names before refreshing. Do not bypass the ownership checks.
- The supported workflow is a single local writer, app stopped, batch mode without `--force`. Do not run concurrent seed processes, modify the schema while seeding, or execute the script in pieces. If a SQL error occurs, rerun only after reviewing it.

## 7. Verification status for this contribution

The fixture data and SQL write scope have been reviewed against the current JDBC schema and service policies. Independent date checks passed for three dates (including leap day). An SQLite translation of the generated SQL passed fresh-seed, same-day repeat, next-day refresh, unrelated-row preservation, wrong-target, additional-payment collision, changed-marker, duplicate-marker and six integrity-check scenarios in memory. The simulation is not a substitute for MySQL execution. The seed was not executed against any existing database during preparation.

Local MySQL verification on 14 December 2026 (original fixture names) returned `SEED_OK`, all 44 expected fixture rows and zero violations for all six checks. After renaming the fixtures, the local database was reinitialized and the application was reported to work with the updated data. The revised SQL retains the same IDs, dates, fees, relationships and write guards; its equipment name markers have been updated consistently. A second live seed and verification run **without resetting the database** is still needed to record repeatability for the revised dataset. Do not report that check as passed until its output has been reviewed.

This contribution adds only test resources and documentation. It does not create branches or commits.

MySQL reference: [INSERT ... ON DUPLICATE KEY UPDATE](https://dev.mysql.com/doc/refman/8.0/en/insert-on-duplicate.html) and [Using mysql in batch mode](https://dev.mysql.com/doc/refman/8.0/en/batch-mode.html).
