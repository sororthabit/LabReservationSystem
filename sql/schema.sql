CREATE DATABASE IF NOT EXISTS lab_reservation_system;

USE lab_reservation_system;

-- 1. Resources table
CREATE TABLE lab_resources (
    resource_id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    location VARCHAR(100),

    CHECK (type IN ('WORKSTATION', 'HARDWARE_KIT')),
    CHECK (status IN ('AVAILABLE', 'MAINTENANCE', 'OUT_OF_SERVICE'))
) ENGINE=InnoDB;

-- 2. Users table
CREATE TABLE lab_users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) UNIQUE NOT NULL,
    role VARCHAR(30) NOT NULL
) ENGINE=InnoDB;

-- 3. Bookings table
CREATE TABLE time_slot_bookings (
    booking_id INT AUTO_INCREMENT PRIMARY KEY,
    resource_id VARCHAR(20) NOT NULL,
    user_id INT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    CONSTRAINT fk_booking_resource
        FOREIGN KEY (resource_id)
        REFERENCES lab_resources(resource_id),

    CONSTRAINT fk_booking_user
        FOREIGN KEY (user_id)
        REFERENCES lab_users(user_id),

    CHECK (end_time > start_time),

    CONSTRAINT chk_booking_status
        CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'COMPLETED')),

    INDEX idx_resource_time (resource_id, start_time, end_time)
) ENGINE=InnoDB;

-- 4. Audit logs table
CREATE TABLE audit_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT,
    action VARCHAR(255) NOT NULL,
    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_log_user
        FOREIGN KEY (user_id)
        REFERENCES lab_users(user_id)
) ENGINE=InnoDB;

-- Sample records for testing

INSERT INTO lab_resources
(resource_id, name, type, status, location)
VALUES
('WS-001', 'Dell Workstation 1', 'WORKSTATION', 'AVAILABLE', 'Lab A'),
('HK-001', 'Arduino Kit 1', 'HARDWARE_KIT', 'AVAILABLE', 'Lab B');

INSERT INTO lab_users (name, email, role)
VALUES
('Test User', 'test@example.com', 'STUDENT');
