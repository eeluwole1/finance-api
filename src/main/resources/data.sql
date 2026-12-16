-- DEMO USERS ─
-- Signed in with one click through POST /api/v1/auth/demo/{customer|staff}.
-- They have no usable password (the value below is not a BCrypt hash, so
-- password login always fails) and demo = true stops them deleting records.
-- Staff (ADMIN) accounts for real use are created by hand, never seeded.
INSERT INTO users (first_name, last_name, email, password, role, demo)
SELECT 'John', 'Smith', 'customer@demo.priscytrust.com', 'demo-account-no-password', 'USER', TRUE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'customer@demo.priscytrust.com');

INSERT INTO users (first_name, last_name, email, password, role, demo)
SELECT 'Morgan', 'Lee', 'adjuster@demo.priscytrust.com', 'demo-account-no-password', 'ADMIN', TRUE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'adjuster@demo.priscytrust.com');

-- CLIENTS ─
INSERT INTO clients (first_name, last_name, email, phone, address, status, created_at)
SELECT 'John', 'Smith', 'john@email.com', '647-555-1234', '123 Main St Toronto', 'ACTIVE', NOW()
WHERE NOT EXISTS (SELECT 1 FROM clients WHERE email = 'john@email.com');

INSERT INTO clients (first_name, last_name, email, phone, address, status, created_at)
SELECT 'Jane', 'Doe', 'jane@email.com', '416-555-5678', '456 King St Toronto', 'ACTIVE', NOW()
WHERE NOT EXISTS (SELECT 1 FROM clients WHERE email = 'jane@email.com');

INSERT INTO clients (first_name, last_name, email, phone, address, status, created_at)
SELECT 'Michael', 'Brown', 'michael@email.com', '905-555-9012', '789 Queen St Toronto', 'ACTIVE', NOW()
WHERE NOT EXISTS (SELECT 1 FROM clients WHERE email = 'michael@email.com');

-- POLICIES ─
INSERT INTO policies (policy_number, type, coverage_amount, premium_amount, start_date, end_date, status, created_at, client_id)
SELECT 'POL-001', 'LIFE', 500000.00, 120.00, '2024-01-01', '2034-01-01', 'ACTIVE', NOW(),
    (SELECT id FROM clients WHERE email = 'john@email.com' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM policies WHERE policy_number = 'POL-001');

INSERT INTO policies (policy_number, type, coverage_amount, premium_amount, start_date, end_date, status, created_at, client_id)
SELECT 'POL-002', 'HEALTH', 100000.00, 85.00, '2024-03-01', '2025-03-01', 'ACTIVE', NOW(),
    (SELECT id FROM clients WHERE email = 'jane@email.com' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM policies WHERE policy_number = 'POL-002');

INSERT INTO policies (policy_number, type, coverage_amount, premium_amount, start_date, end_date, status, created_at, client_id)
SELECT 'POL-003', 'AUTO', 50000.00, 210.00, '2023-06-01', '2024-06-01', 'EXPIRED', NOW(),
    (SELECT id FROM clients WHERE email = 'michael@email.com' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM policies WHERE policy_number = 'POL-003');

INSERT INTO policies (policy_number, type, coverage_amount, premium_amount, start_date, end_date, status, created_at, client_id)
SELECT 'POL-004', 'HOME', 750000.00, 175.00, '2024-07-01', '2025-07-01', 'ACTIVE', NOW(),
    (SELECT id FROM clients WHERE email = 'john@email.com' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM policies WHERE policy_number = 'POL-004');

-- The demo customer owns John Smith's client record (and so his policies).
UPDATE clients SET owner_user_id = (SELECT id FROM users WHERE email = 'customer@demo.priscytrust.com' LIMIT 1)
WHERE email = 'john@email.com' AND owner_user_id IS NULL;

-- BENEFICIARIES (John's life policy, 70/30) ─
INSERT INTO beneficiaries (policy_id, first_name, last_name, email, phone, relationship, percentage, status, created_at)
SELECT (SELECT id FROM policies WHERE policy_number = 'POL-001' LIMIT 1),
    'Jane', 'Smith', 'jane.smith@email.com', '647-555-2468', 'Spouse', 70, 'ACTIVE', NOW()
WHERE NOT EXISTS (SELECT 1 FROM beneficiaries WHERE email = 'jane.smith@email.com');

INSERT INTO beneficiaries (policy_id, first_name, last_name, email, phone, relationship, percentage, status, created_at)
SELECT (SELECT id FROM policies WHERE policy_number = 'POL-001' LIMIT 1),
    'Ava', 'Smith', 'ava.smith@email.com', '647-555-1357', 'Daughter', 30, 'ACTIVE', NOW()
WHERE NOT EXISTS (SELECT 1 FROM beneficiaries WHERE email = 'ava.smith@email.com');

-- CLAIMS (one waiting in the staff queue) ─
INSERT INTO claims (client_id, policy_id, type, amount, description, status, created_at)
SELECT (SELECT id FROM clients WHERE email = 'john@email.com' LIMIT 1),
    (SELECT id FROM policies WHERE policy_number = 'POL-004' LIMIT 1),
    'HOME', 3200.00, 'A pipe burst in the basement and damaged the flooring and drywall.', 'SUBMITTED', NOW()
WHERE NOT EXISTS (SELECT 1 FROM claims WHERE description LIKE 'A pipe burst in the basement%');

INSERT INTO claim_events (claim_id, status, actor_user_id, actor_name, note, created_at)
SELECT c.id, 'SUBMITTED', (SELECT id FROM users WHERE email = 'customer@demo.priscytrust.com' LIMIT 1), 'John Smith', NULL, c.created_at
FROM claims c
WHERE c.description LIKE 'A pipe burst in the basement%'
  AND NOT EXISTS (SELECT 1 FROM claim_events e WHERE e.claim_id = c.id);
