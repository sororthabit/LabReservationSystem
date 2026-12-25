CREATE DATABASE IF NOT EXISTS lab_reservation_system;
USE lab_reservation_system;

CREATE TABLE IF NOT EXISTS lab_resources (
    resource_id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE'
);

CREATE TABLE IF NOT EXISTS time_slot_bookings (
    booking_id INT AUTO_INCREMENT PRIMARY KEY,
    resource_id VARCHAR(50) NOT NULL,
    user_id INT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_resource FOREIGN KEY (resource_id) REFERENCES lab_resources(resource_id)
);

INSERT IGNORE INTO lab_resources (resource_id, name, status)
VALUES ('WS-001', 'Workstation 001', 'AVAILABLE');
