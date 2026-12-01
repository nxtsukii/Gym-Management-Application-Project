-- Target: MySQL 8.0.16 or later.
-- This creates the schema only; it does not delete existing databases or data.

CREATE DATABASE IF NOT EXISTS gym_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE gym_management;

CREATE TABLE app_accounts (
    account_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    `role` ENUM('OWNER', 'STAFF') NOT NULL
);

CREATE TABLE members (
    member_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(100) NULL,
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Membership date-range overlap is validated by the application service.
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
        CHECK (amount > 0),

    -- The payment service must also verify amount equals the membership fee.
    CONSTRAINT uq_payments_membership
        UNIQUE (membership_id)
);

-- The one-check-in-per-day rule is validated by the application service.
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
    personnel_type ENUM('STAFF', 'PERSONAL_TRAINER') NOT NULL
);

CREATE TABLE equipment (
    equipment_id INT AUTO_INCREMENT PRIMARY KEY,
    equipment_name VARCHAR(100) NOT NULL,
    equipment_condition ENUM('GOOD', 'FAIR', 'POOR') NOT NULL,
    maintenance_status ENUM('OK', 'NEEDS_MAINTENANCE', 'UNDER_MAINTENANCE') NOT NULL,
    maintenance_note TEXT NULL
);
