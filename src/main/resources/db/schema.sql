-- Target: MySQL 8.0.16 or later.
-- This creates the schema only; it does not delete existing databases or data.

CREATE DATABASE IF NOT EXISTS gym_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE gym_management;

-- Setup provisions one owner account and one shared staff account; the role constraint prevents duplicates.
CREATE TABLE app_accounts (
    account_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    `role` ENUM('OWNER', 'STAFF') NOT NULL,

    CONSTRAINT uq_app_accounts_role
        UNIQUE (`role`)
);

CREATE TABLE members (
    member_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(100) NULL,
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Membership date ranges for the same member must not overlap; the application service validates this.
CREATE TABLE memberships (
    membership_id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    fee DECIMAL(12, 0) NOT NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT fk_memberships_member
        FOREIGN KEY (member_id)
        REFERENCES members(member_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT chk_membership_dates
        CHECK (end_date >= start_date),

    CONSTRAINT chk_membership_fee
        CHECK (fee >= 0),

    INDEX idx_memberships_member_dates (member_id, start_date, end_date)
);

CREATE TABLE payments (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    membership_id INT NOT NULL,
    amount DECIMAL(12, 0) NOT NULL,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_payments_membership
        FOREIGN KEY (membership_id)
        REFERENCES memberships(membership_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT chk_payment_amount
        CHECK (amount >= 0),

    -- The payment service must verify amount equals the membership fee.
    -- A zero-amount payment records settlement of a zero-fee membership.
    CONSTRAINT uq_payments_membership
        UNIQUE (membership_id)
);

-- The application service allows check-in only for an active membership and enforces
-- one check-in per member per calendar day across all of that member's memberships.
CREATE TABLE attendance (
    attendance_id INT AUTO_INCREMENT PRIMARY KEY,
    membership_id INT NOT NULL,
    checkin_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_attendance_membership
        FOREIGN KEY (membership_id)
        REFERENCES memberships(membership_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    INDEX idx_attendance_membership_checkin (membership_id, checkin_at)
);

CREATE TABLE personnel (
    personnel_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(100) NULL,
    personnel_type ENUM('STAFF', 'PERSONAL_TRAINER') NOT NULL,
    personnel_status ENUM('ACTIVE', 'ON_LEAVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    staff_shift VARCHAR(100) NULL,
    trainer_specialty VARCHAR(100) NULL,

    CONSTRAINT chk_personnel_role_detail
        CHECK (
            (personnel_type = 'STAFF' AND trainer_specialty IS NULL)
            OR (personnel_type = 'PERSONAL_TRAINER' AND staff_shift IS NULL)
        )
);

CREATE TABLE equipment (
    equipment_id INT AUTO_INCREMENT PRIMARY KEY,
    equipment_name VARCHAR(100) NOT NULL,
    equipment_category VARCHAR(60) NOT NULL,
    location VARCHAR(120) NOT NULL,
    registered_on DATE NOT NULL,
    purchase_date DATE NULL,
    general_notes TEXT NULL,
    maintenance_required BOOLEAN NOT NULL DEFAULT FALSE,
    maintenance_interval_months SMALLINT UNSIGNED NULL,
    next_maintenance_date DATE NULL,
    maintenance_status ENUM('OPERATING', 'UNDER_MAINTENANCE')
        NOT NULL DEFAULT 'OPERATING',
    is_retired BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT chk_equipment_maintenance_schedule
        CHECK (
            (
                maintenance_required = TRUE
                AND maintenance_interval_months IS NOT NULL
                AND maintenance_interval_months > 0
                AND next_maintenance_date IS NOT NULL
            )
            OR (
                maintenance_required = FALSE
                AND maintenance_interval_months IS NULL
                AND next_maintenance_date IS NULL
                AND maintenance_status = 'OPERATING'
            )
        ),

    INDEX idx_equipment_schedule (maintenance_required, next_maintenance_date, is_retired)
);

CREATE TABLE equipment_maintenance_history (
    maintenance_record_id INT AUTO_INCREMENT PRIMARY KEY,
    equipment_id INT NOT NULL,
    completed_on DATE NOT NULL,
    notes TEXT NOT NULL,

    CONSTRAINT fk_equipment_maintenance_history_equipment
        FOREIGN KEY (equipment_id)
        REFERENCES equipment(equipment_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    INDEX idx_equipment_maintenance_history_date (equipment_id, completed_on)
);
