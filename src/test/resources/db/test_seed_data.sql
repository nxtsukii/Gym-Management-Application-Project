-- Fictional UI fixtures for the Gym Management Application.
-- Target: LOCAL MySQL 8.0.16+, backend/jdbc-repositories at f6473c0.
-- Run as ONE batch in a fresh connection with gym_management_test selected.
-- Do not use --force or execute statements individually. See docs/test-seed-data.md.
-- No schema changes, account changes, DELETE, TRUNCATE, or DROP.
-- Reserved IDs and exact markers make this dataset refreshable, not append-only.
-- Stop the app and other test writers before running.

SET @seed_ok = 0;
SET @seed_conflict = 1;
SET @seed_schema_ok = 0;
SET @seed_target_ok = (BINARY DATABASE() <=> BINARY 'gym_management_test');
SET @seed_now = CURRENT_TIMESTAMP();
SET @seed_today = DATE(@seed_now);

-- All target tables must exist and use transactional storage.
-- The transaction's isolation level also protects the collision preflight.
SET TRANSACTION ISOLATION LEVEL SERIALIZABLE;
START TRANSACTION;
SELECT COUNT(*) = 7 INTO @seed_schema_ok
FROM information_schema.tables
WHERE BINARY table_schema = BINARY 'gym_management_test'
  AND table_name IN ('members', 'memberships', 'payments', 'attendance',
                     'personnel', 'equipment', 'equipment_maintenance_history')
  AND engine = 'InnoDB';

-- Refuse ID collisions, moved/renamed ownership markers, duplicate fixture
-- markers at other IDs, and extra memberships/payments/check-ins/history
-- attached to fixture records. In particular, never overwrite a UI-created
-- payment on a deliberately unpaid fixture or move another user's check-in.
-- NULL-safe comparisons also detect a removed ownership marker.
SET @seed_conflict = (
EXISTS (
        SELECT 1 FROM gym_management_test.members
        WHERE (member_id IN (910001, 910002, 910003, 910004, 910005, 910006, 910007, 910008)
               OR email IN ('gym.seed.member.01@example.test', 'gym.seed.member.02@example.test',
        'gym.seed.member.03@example.test', 'gym.seed.member.04@example.test', 'gym.seed.member.05@example.test',
        'gym.seed.member.06@example.test', 'gym.seed.member.07@example.test', 'gym.seed.member.08@example.test'))
          AND NOT (BINARY email <=> BINARY CASE member_id
                WHEN 910001 THEN 'gym.seed.member.01@example.test'
                WHEN 910002 THEN 'gym.seed.member.02@example.test'
                WHEN 910003 THEN 'gym.seed.member.03@example.test'
                WHEN 910004 THEN 'gym.seed.member.04@example.test'
                WHEN 910005 THEN 'gym.seed.member.05@example.test'
                WHEN 910006 THEN 'gym.seed.member.06@example.test'
                WHEN 910007 THEN 'gym.seed.member.07@example.test'
                WHEN 910008 THEN 'gym.seed.member.08@example.test'
                ELSE NULL END)
    )
    OR EXISTS (
        SELECT 1 FROM gym_management_test.memberships
        WHERE (membership_id IN (920001, 920002, 920003, 920004, 920005, 920006, 920007, 920008, 920009)
               OR member_id IN (910001, 910002, 910003, 910004, 910005, 910006, 910007, 910008))
          AND NOT (member_id <=> CASE membership_id
                WHEN 920001 THEN 910001
                WHEN 920002 THEN 910002
                WHEN 920003 THEN 910003
                WHEN 920004 THEN 910004
                WHEN 920005 THEN 910005
                WHEN 920006 THEN 910006
                WHEN 920007 THEN 910007
                WHEN 920008 THEN 910008
                WHEN 920009 THEN 910008
                ELSE NULL END)
    )
    OR EXISTS (
        SELECT 1 FROM gym_management_test.payments
        WHERE (payment_id IN (930001, 930003, 930004, 930005, 930007, 930008, 930009)
               OR membership_id IN (920001, 920002, 920003, 920004, 920005, 920006, 920007, 920008, 920009))
          AND NOT (membership_id <=> CASE payment_id
                WHEN 930001 THEN 920001
                WHEN 930003 THEN 920003
                WHEN 930004 THEN 920004
                WHEN 930005 THEN 920005
                WHEN 930007 THEN 920007
                WHEN 930008 THEN 920008
                WHEN 930009 THEN 920009
                ELSE NULL END)
    )
    OR EXISTS (
        SELECT 1 FROM gym_management_test.attendance
        WHERE (attendance_id IN (940001, 940002, 940003, 940005, 940006, 940008, 940009)
               OR membership_id IN (920001, 920002, 920003, 920004, 920005, 920006, 920007, 920008, 920009))
          AND NOT (membership_id <=> CASE attendance_id
                WHEN 940001 THEN 920001
                WHEN 940002 THEN 920002
                WHEN 940003 THEN 920003
                WHEN 940005 THEN 920005
                WHEN 940006 THEN 920006
                WHEN 940008 THEN 920008
                WHEN 940009 THEN 920009
                ELSE NULL END)
    )
    OR EXISTS (
        SELECT 1 FROM gym_management_test.personnel
        WHERE (personnel_id IN (950001, 950002, 950003, 950004)
               OR email IN ('gym.seed.personnel.01@example.test', 'gym.seed.personnel.02@example.test',
        'gym.seed.personnel.03@example.test', 'gym.seed.personnel.04@example.test'))
          AND NOT (BINARY email <=> BINARY CASE personnel_id
                WHEN 950001 THEN 'gym.seed.personnel.01@example.test'
                WHEN 950002 THEN 'gym.seed.personnel.02@example.test'
                WHEN 950003 THEN 'gym.seed.personnel.03@example.test'
                WHEN 950004 THEN 'gym.seed.personnel.04@example.test'
                ELSE NULL END)
    )
    OR EXISTS (
        SELECT 1 FROM gym_management_test.equipment
        WHERE (equipment_id IN (960001, 960002, 960003, 960004, 960005, 960006, 960007)
               OR equipment_name IN ('Treadmill - due in 14 days', 'Bike - due in 15 days',
        'Rower - due today', 'Cable machine - overdue', 'Leg press - under maintenance',
        'Dumbbell rack - unscheduled', 'Elliptical - retired'))
          AND NOT (BINARY equipment_name <=> BINARY CASE equipment_id
                WHEN 960001 THEN 'Treadmill - due in 14 days'
                WHEN 960002 THEN 'Bike - due in 15 days'
                WHEN 960003 THEN 'Rower - due today'
                WHEN 960004 THEN 'Cable machine - overdue'
                WHEN 960005 THEN 'Leg press - under maintenance'
                WHEN 960006 THEN 'Dumbbell rack - unscheduled'
                WHEN 960007 THEN 'Elliptical - retired'
                ELSE NULL END)
    )
    OR EXISTS (
        SELECT 1 FROM gym_management_test.equipment_maintenance_history
        WHERE (maintenance_record_id IN (970001, 970002)
               OR equipment_id IN (960001, 960002, 960003, 960004, 960005, 960006, 960007))
          AND NOT (equipment_id <=> CASE maintenance_record_id
                WHEN 970001 THEN 960001
                WHEN 970002 THEN 960001
                ELSE NULL END)
    )
);
SET @seed_ok = IF(@seed_target_ok = 1 AND @seed_schema_ok = 1
                  AND @seed_conflict = 0 AND @@SESSION.foreign_key_checks = 1,
                  1, 0);
SELECT CASE
    WHEN @seed_target_ok <> 1 THEN 'ABORTED: select gym_management_test explicitly.'
    WHEN @seed_schema_ok <> 1 THEN 'ABORTED: current JDBC test schema is required.'
    WHEN @@SESSION.foreign_key_checks <> 1 THEN 'ABORTED: foreign key checks must be enabled.'
    WHEN @seed_conflict <> 0 THEN 'ABORTED: fixture ID/marker collision or additional dependent records.'
    WHEN @seed_ok = 1 THEN 'OK: preflight passed.'
    ELSE 'ABORTED: preflight did not pass.'
END AS seed_preflight;

-- Every write is fully qualified AND guarded. Upserts refresh only the
-- verified fixtures. Incoming column aliases avoid deprecated VALUES().

-- 8 members fixture rows.
INSERT INTO gym_management_test.members
    (member_id, full_name, phone, email, joined_at)
SELECT incoming.s_member_id, incoming.s_full_name, incoming.s_phone, incoming.s_email, incoming.s_joined_at
FROM (
    SELECT 910001 AS s_member_id, 'Phan Lê Trường An' AS s_full_name, '0000000101' AS s_phone,
        'gym.seed.member.01@example.test' AS s_email, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -90 DAY),
        '09:00:00') AS s_joined_at
    UNION ALL SELECT 910002, 'Huỳnh Tài Đức', '0000000102', 'gym.seed.member.02@example.test',
        TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -90 DAY), '09:00:00')
    UNION ALL SELECT 910003, 'Đặng Hoàng Thành', '0000000103', 'gym.seed.member.03@example.test',
        TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -90 DAY), '09:00:00')
    UNION ALL SELECT 910004, 'Trần Vinh', '0000000104', 'gym.seed.member.04@example.test',
        TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -90 DAY), '09:00:00')
    UNION ALL SELECT 910005, 'Nguyễn Đức Mạnh', '0000000105', 'gym.seed.member.05@example.test',
        TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -90 DAY), '09:00:00')
    UNION ALL SELECT 910006, 'Huỳnh Nguyễn Quỳnh Hương', '0000000106', 'gym.seed.member.06@example.test',
        TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -90 DAY), '09:00:00')
    UNION ALL SELECT 910007, 'Bùi Thái Bình', '0000000107', 'gym.seed.member.07@example.test',
        TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -90 DAY), '09:00:00')
    UNION ALL SELECT 910008, 'Nguyễn Thị Mỹ Hạnh', '0000000108', 'gym.seed.member.08@example.test',
        TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -90 DAY), '09:00:00')
) AS incoming
WHERE @seed_ok = 1 AND BINARY DATABASE() = BINARY 'gym_management_test'
ON DUPLICATE KEY UPDATE
    full_name = incoming.s_full_name,
    phone = incoming.s_phone,
    joined_at = incoming.s_joined_at;

-- 9 memberships fixture rows.
INSERT INTO gym_management_test.memberships
    (membership_id, member_id, start_date, end_date, fee, is_enabled)
SELECT incoming.s_membership_id, incoming.s_member_id, incoming.s_start_date, incoming.s_end_date, incoming.s_fee,
        incoming.s_is_enabled
FROM (
    SELECT 920001 AS s_membership_id, 910001 AS s_member_id, DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -16 DAY) AS s_start_date, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 14 DAY) AS s_end_date,
        450000 AS s_fee, 1 AS s_is_enabled
    UNION ALL SELECT 920002, 910002, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -15 DAY),
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 15 DAY), 500000, 1
    UNION ALL SELECT 920003, 910003, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -35 DAY),
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -5 DAY), 350000, 1
    UNION ALL SELECT 920004, 910004, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -20 DAY),
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 10 DAY), 400000, 0
    UNION ALL SELECT 920005, 910005, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -10 DAY),
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 20 DAY), 0, 1
    UNION ALL SELECT 920006, 910006, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -11 DAY),
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 19 DAY), 0, 1
    UNION ALL SELECT 920007, 910007, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 5 DAY),
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 35 DAY), 600000, 1
    UNION ALL SELECT 920008, 910008, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -65 DAY),
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -31 DAY), 300000, 1
    UNION ALL SELECT 920009, 910008, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -30 DAY),
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 3 DAY), 450000, 1
) AS incoming
WHERE @seed_ok = 1 AND BINARY DATABASE() = BINARY 'gym_management_test'
ON DUPLICATE KEY UPDATE
    start_date = incoming.s_start_date,
    end_date = incoming.s_end_date,
    fee = incoming.s_fee,
    is_enabled = incoming.s_is_enabled;

-- 7 payments fixture rows.
INSERT INTO gym_management_test.payments
    (payment_id, membership_id, amount, paid_at)
SELECT incoming.s_payment_id, incoming.s_membership_id, incoming.s_amount, incoming.s_paid_at
FROM (
    SELECT 930001 AS s_payment_id, 920001 AS s_membership_id, 450000 AS s_amount,
        TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -16 DAY), '10:00:00') AS s_paid_at
    UNION ALL SELECT 930003, 920003, 350000, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -35 DAY), '10:00:00')
    UNION ALL SELECT 930004, 920004, 400000, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -20 DAY), '10:00:00')
    UNION ALL SELECT 930005, 920005, 0, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -10 DAY), '10:00:00')
    UNION ALL SELECT 930007, 920007, 600000, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -1 DAY), '10:00:00')
    UNION ALL SELECT 930008, 920008, 300000, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -65 DAY), '10:00:00')
    UNION ALL SELECT 930009, 920009, 450000, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -30 DAY), '10:00:00')
) AS incoming
WHERE @seed_ok = 1 AND BINARY DATABASE() = BINARY 'gym_management_test'
ON DUPLICATE KEY UPDATE
    amount = incoming.s_amount,
    paid_at = incoming.s_paid_at;

-- 7 attendance fixture rows.
INSERT INTO gym_management_test.attendance
    (attendance_id, membership_id, checkin_at)
SELECT incoming.s_attendance_id, incoming.s_membership_id, incoming.s_checkin_at
FROM (
    SELECT 940001 AS s_attendance_id, 920001 AS s_membership_id, @seed_now AS s_checkin_at
    UNION ALL SELECT 940002, 920002, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -2 DAY), '17:00:00')
    UNION ALL SELECT 940003, 920003, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -6 DAY), '17:00:00')
    UNION ALL SELECT 940005, 920005, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -1 DAY), '17:00:00')
    UNION ALL SELECT 940006, 920006, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -1 DAY), '17:00:00')
    UNION ALL SELECT 940008, 920008, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -35 DAY), '17:00:00')
    UNION ALL SELECT 940009, 920009, TIMESTAMP(DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -2 DAY), '17:00:00')
) AS incoming
WHERE @seed_ok = 1 AND BINARY DATABASE() = BINARY 'gym_management_test'
ON DUPLICATE KEY UPDATE
    checkin_at = incoming.s_checkin_at;

-- 4 personnel fixture rows.
INSERT INTO gym_management_test.personnel
    (personnel_id, full_name, phone, email, personnel_type, personnel_status, staff_shift, trainer_specialty)
SELECT incoming.s_personnel_id, incoming.s_full_name, incoming.s_phone, incoming.s_email, incoming.s_personnel_type,
        incoming.s_personnel_status, incoming.s_staff_shift, incoming.s_trainer_specialty
FROM (
    SELECT 950001 AS s_personnel_id, 'Nguyễn Đỗ Khánh Trình' AS s_full_name, '0000000201' AS s_phone,
        'gym.seed.personnel.01@example.test' AS s_email, 'STAFF' AS s_personnel_type, 'ACTIVE' AS s_personnel_status,
        'Morning' AS s_staff_shift, NULL AS s_trainer_specialty
    UNION ALL SELECT 950002, 'Phạm Hữu Hải Nam', '0000000202', 'gym.seed.personnel.02@example.test', 'STAFF',
        'ON_LEAVE', 'Evening', NULL
    UNION ALL SELECT 950003, 'Tạ Trần Vinh Quang', '0000000203', 'gym.seed.personnel.03@example.test',
        'PERSONAL_TRAINER', 'ACTIVE', NULL, 'Strength'
    UNION ALL SELECT 950004, 'Trần Huỳnh Bảo Ngọc', '0000000204', 'gym.seed.personnel.04@example.test',
        'PERSONAL_TRAINER', 'INACTIVE', NULL, 'Mobility'
) AS incoming
WHERE @seed_ok = 1 AND BINARY DATABASE() = BINARY 'gym_management_test'
ON DUPLICATE KEY UPDATE
    full_name = incoming.s_full_name,
    phone = incoming.s_phone,
    personnel_type = incoming.s_personnel_type,
    personnel_status = incoming.s_personnel_status,
    staff_shift = incoming.s_staff_shift,
    trainer_specialty = incoming.s_trainer_specialty;

-- 7 equipment fixture rows.
INSERT INTO gym_management_test.equipment
    (equipment_id, equipment_name, equipment_category, location, registered_on, purchase_date, general_notes,
        maintenance_required, maintenance_interval_months, next_maintenance_date, maintenance_status, is_retired)
SELECT incoming.s_equipment_id, incoming.s_equipment_name, incoming.s_equipment_category, incoming.s_location,
        incoming.s_registered_on, incoming.s_purchase_date, incoming.s_general_notes, incoming.s_maintenance_required,
        incoming.s_maintenance_interval_months, incoming.s_next_maintenance_date, incoming.s_maintenance_status,
        incoming.s_is_retired
FROM (
    SELECT 960001 AS s_equipment_id, 'Treadmill - due in 14 days' AS s_equipment_name,
        'Cardio' AS s_equipment_category, 'Demo zone A' AS s_location, DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -180 DAY) AS s_registered_on, DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -190 DAY) AS s_purchase_date, 'Fictional UI test fixture.' AS s_general_notes,
        1 AS s_maintenance_required, 3 AS s_maintenance_interval_months, DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL 14 DAY) AS s_next_maintenance_date, 'OPERATING' AS s_maintenance_status, 0 AS s_is_retired
    UNION ALL SELECT 960002, 'Bike - due in 15 days', 'Cardio', 'Demo zone A',
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -180 DAY), DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -190 DAY), 'Fictional UI test fixture.', 1, 3, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 15 DAY),
        'OPERATING', 0
    UNION ALL SELECT 960003, 'Rower - due today', 'Cardio', 'Demo zone A', DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -180 DAY), DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -190 DAY), 'Fictional UI test fixture.', 1,
        3, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 0 DAY), 'OPERATING', 0
    UNION ALL SELECT 960004, 'Cable machine - overdue', 'Strength', 'Demo zone B',
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -180 DAY), DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -190 DAY), 'Fictional UI test fixture.', 1, 3, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -5 DAY),
        'OPERATING', 0
    UNION ALL SELECT 960005, 'Leg press - under maintenance', 'Strength', 'Demo zone B',
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -180 DAY), DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -190 DAY), 'Fictional UI test fixture.', 1, 3, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 30 DAY),
        'UNDER_MAINTENANCE', 0
    UNION ALL SELECT 960006, 'Dumbbell rack - unscheduled', 'Free weights', 'Demo zone C',
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -180 DAY), DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -190 DAY), 'Fictional UI test fixture.', 0, NULL, NULL, 'OPERATING', 0
    UNION ALL SELECT 960007, 'Elliptical - retired', 'Cardio', 'Demo storage',
        DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -180 DAY), DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -190 DAY), 'Fictional UI test fixture.', 1, 3, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL 3 DAY),
        'OPERATING', 1
) AS incoming
WHERE @seed_ok = 1 AND BINARY DATABASE() = BINARY 'gym_management_test'
ON DUPLICATE KEY UPDATE
    equipment_category = incoming.s_equipment_category,
    location = incoming.s_location,
    registered_on = incoming.s_registered_on,
    purchase_date = incoming.s_purchase_date,
    general_notes = incoming.s_general_notes,
    maintenance_required = incoming.s_maintenance_required,
    maintenance_interval_months = incoming.s_maintenance_interval_months,
    next_maintenance_date = incoming.s_next_maintenance_date,
    maintenance_status = incoming.s_maintenance_status,
    is_retired = incoming.s_is_retired;

-- 2 equipment_maintenance_history fixture rows.
INSERT INTO gym_management_test.equipment_maintenance_history
    (maintenance_record_id, equipment_id, completed_on, notes)
SELECT incoming.s_maintenance_record_id, incoming.s_equipment_id, incoming.s_completed_on, incoming.s_notes
FROM (
    SELECT 970001 AS s_maintenance_record_id, 960001 AS s_equipment_id, DATE_ADD(CAST(@seed_today AS DATE),
        INTERVAL -100 DAY) AS s_completed_on, 'Routine inspection.' AS s_notes
    UNION ALL SELECT 970002, 960001, DATE_ADD(CAST(@seed_today AS DATE), INTERVAL -75 DAY),
        'Belt checked and cleaned.'
) AS incoming
WHERE @seed_ok = 1 AND BINARY DATABASE() = BINARY 'gym_management_test'
ON DUPLICATE KEY UPDATE
    completed_on = incoming.s_completed_on,
    notes = incoming.s_notes;

COMMIT;

-- SEED_OK means the guarded transaction completed. ABORTED means it made
-- no changes; check the preflight message. A SQL error in batch mode stops
-- execution and the connection rolls back an uncommitted transaction.
SELECT IF(@seed_ok = 1, 'SEED_OK', 'SEED_ABORTED') AS seed_result,
       @seed_today AS fixture_date;
