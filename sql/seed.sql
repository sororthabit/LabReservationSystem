USE lab_reservation_system;

-- Seed lab resources without duplicating on re-run
INSERT INTO lab_resources (resource_id, name, type, status, location)
SELECT 'WS-001', 'Dell Workstation 1', 'WORKSTATION', 'AVAILABLE', 'Lab A'
WHERE NOT EXISTS (
    SELECT 1 FROM lab_resources WHERE resource_id = 'WS-001'
);

INSERT INTO lab_resources (resource_id, name, type, status, location)
SELECT 'HK-001', 'Arduino Kit 1', 'HARDWARE_KIT', 'AVAILABLE', 'Lab B'
WHERE NOT EXISTS (
    SELECT 1 FROM lab_resources WHERE resource_id = 'HK-001'
);

-- Seed test user without duplicating on re-run
INSERT INTO lab_users (name, email, role)
SELECT 'Test User', 'test@example.com', 'STUDENT'
WHERE NOT EXISTS (
    SELECT 1 FROM lab_users WHERE email = 'test@example.com'
);
