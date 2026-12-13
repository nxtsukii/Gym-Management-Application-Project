-- Read-only verification. Run against the local gym_management_test database.
-- Expected counts and zero-violation checks are listed in docs/test-seed-data.md.
SET @verify_target = (BINARY DATABASE() <=> BINARY 'gym_management_test');
SELECT IF(@verify_target = 1, 'OK', 'ABORTED: select gym_management_test') AS verify_target;

-- Expected row counts; run after a successful seed on the same calendar day.
SELECT 'members' AS fixture_table, 8 AS expected_count, COUNT(*) AS actual_count
FROM gym_management_test.members
WHERE @verify_target = 1 AND member_id IN (910001, 910002, 910003, 910004, 910005, 910006, 910007, 910008)
UNION ALL
SELECT 'memberships' AS fixture_table, 9 AS expected_count, COUNT(*) AS actual_count
FROM gym_management_test.memberships
WHERE @verify_target = 1 AND membership_id IN (920001, 920002, 920003, 920004, 920005, 920006, 920007, 920008, 920009)
UNION ALL
SELECT 'payments' AS fixture_table, 7 AS expected_count, COUNT(*) AS actual_count
FROM gym_management_test.payments
WHERE @verify_target = 1 AND payment_id IN (930001, 930003, 930004, 930005, 930007, 930008, 930009)
UNION ALL
SELECT 'attendance' AS fixture_table, 7 AS expected_count, COUNT(*) AS actual_count
FROM gym_management_test.attendance
WHERE @verify_target = 1 AND attendance_id IN (940001, 940002, 940003, 940005, 940006, 940008, 940009)
UNION ALL
SELECT 'personnel' AS fixture_table, 4 AS expected_count, COUNT(*) AS actual_count
FROM gym_management_test.personnel
WHERE @verify_target = 1 AND personnel_id IN (950001, 950002, 950003, 950004)
UNION ALL
SELECT 'equipment' AS fixture_table, 7 AS expected_count, COUNT(*) AS actual_count
FROM gym_management_test.equipment
WHERE @verify_target = 1 AND equipment_id IN (960001, 960002, 960003, 960004, 960005, 960006, 960007)
UNION ALL
SELECT 'equipment_maintenance_history' AS fixture_table, 2 AS expected_count, COUNT(*) AS actual_count
FROM gym_management_test.equipment_maintenance_history
WHERE @verify_target = 1 AND maintenance_record_id IN (970001, 970002);

-- Membership and payment cases (14-day dashboard warning boundary).
SELECT m.full_name, s.membership_id, s.start_date, s.end_date,
       CASE WHEN s.is_enabled = 0 OR s.start_date > CURRENT_DATE() THEN 'INACTIVE'
            WHEN s.end_date < CURRENT_DATE() THEN 'EXPIRED' ELSE 'ACTIVE' END AS membership_status,
       CASE WHEN s.is_enabled = 1 AND s.start_date <= CURRENT_DATE()
                 AND s.end_date <= DATE_ADD(CURRENT_DATE(), INTERVAL 14 DAY)
            THEN IF(s.end_date < CURRENT_DATE(), 'EXPIRED', 'EXPIRING') ELSE 'NONE' END AS expiry_alert,
       s.fee, p.amount AS recorded_payment,
       IF(p.payment_id IS NULL, 'UNPAID', 'PAID') AS payment_status
FROM gym_management_test.members m
JOIN gym_management_test.memberships s ON s.member_id = m.member_id
LEFT JOIN gym_management_test.payments p ON p.membership_id = s.membership_id
WHERE @verify_target = 1 AND m.member_id IN (910001,910002,910003,910004,910005,910006,910007,910008)
ORDER BY m.member_id, s.start_date;

-- Equipment warning and effective status (derived by the service).
SELECT e.equipment_name, e.maintenance_required, e.next_maintenance_date,
       CASE WHEN e.maintenance_required = 1 AND e.next_maintenance_date <= CURRENT_DATE()
            THEN 'UNDER_MAINTENANCE' ELSE e.maintenance_status END AS effective_status,
       e.is_retired,
       CASE WHEN e.is_retired = 0 AND e.maintenance_required = 1
                 AND (e.maintenance_status = 'UNDER_MAINTENANCE'
                      OR e.next_maintenance_date <= DATE_ADD(CURRENT_DATE(), INTERVAL 14 DAY))
            THEN 'WARNING' ELSE 'NONE' END AS maintenance_alert
FROM gym_management_test.equipment e
WHERE @verify_target = 1 AND e.equipment_id IN (960001,960002,960003,960004,960005,960006,960007)
ORDER BY e.equipment_id;

-- Every violation count must be zero. Checks include any additional child
-- records attached to the fixture parents, not just the original child IDs.
SELECT 'overlapping membership periods' AS validation, COUNT(*) AS violations
FROM gym_management_test.memberships a
JOIN gym_management_test.memberships b ON a.member_id = b.member_id
    AND a.membership_id < b.membership_id
    AND a.start_date <= b.end_date AND b.start_date <= a.end_date
WHERE @verify_target = 1 AND a.member_id IN (910001,910002,910003,910004,910005,910006,910007,910008)
UNION ALL
SELECT 'payment amount differs from membership fee', COUNT(*)
FROM gym_management_test.payments p
JOIN gym_management_test.memberships s ON s.membership_id = p.membership_id
WHERE @verify_target = 1 AND s.member_id IN (910001,910002,910003,910004,910005,910006,910007,910008)
  AND p.amount <> s.fee
UNION ALL
SELECT 'invalid check-in date/status', COUNT(*)
FROM gym_management_test.attendance a
JOIN gym_management_test.memberships s ON s.membership_id = a.membership_id
WHERE @verify_target = 1 AND s.member_id IN (910001,910002,910003,910004,910005,910006,910007,910008)
  AND (s.is_enabled = 0 OR DATE(a.checkin_at) NOT BETWEEN s.start_date AND s.end_date
       OR a.checkin_at > CURRENT_TIMESTAMP())
UNION ALL
SELECT 'duplicate member/day check-ins', COUNT(*)
FROM (
    SELECT s.member_id, DATE(a.checkin_at) AS visit_day
    FROM gym_management_test.attendance a
    JOIN gym_management_test.memberships s ON s.membership_id = a.membership_id
    WHERE @verify_target = 1 AND s.member_id IN (910001,910002,910003,910004,910005,910006,910007,910008)
    GROUP BY s.member_id, DATE(a.checkin_at)
    HAVING COUNT(*) > 1
) AS duplicates
UNION ALL
SELECT 'invalid personnel role details', COUNT(*)
FROM gym_management_test.personnel
WHERE @verify_target = 1 AND personnel_id IN (950001,950002,950003,950004)
  AND ((personnel_type = 'STAFF' AND trainer_specialty IS NOT NULL)
       OR (personnel_type = 'PERSONAL_TRAINER' AND staff_shift IS NOT NULL))
UNION ALL
SELECT 'invalid equipment maintenance dates', COUNT(*)
FROM gym_management_test.equipment_maintenance_history h
JOIN gym_management_test.equipment e ON e.equipment_id = h.equipment_id
WHERE @verify_target = 1 AND e.equipment_id IN (960001,960002,960003,960004,960005,960006,960007)
  AND (h.completed_on < e.registered_on OR h.completed_on > CURRENT_DATE()
       OR (e.next_maintenance_date IS NOT NULL AND h.completed_on > e.next_maintenance_date));
