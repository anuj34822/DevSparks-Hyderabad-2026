-- Seed data for Legacy Netbanking
-- Passwords are BCrypt hashes (work factor 12) — Issue #1
-- Plaintext: admin=admin123, user1=password1, user2=password2

INSERT OR IGNORE INTO USERS (id, username, password, role, email) VALUES (1, 'admin', '$2a$12$t5aUW2cr99fYVJMDe6k1r.OMramH/KhL0G6JbCBk.AbhEX2S9RRcm', 'ADMIN', 'admin@bank.example.com');
INSERT OR IGNORE INTO USERS (id, username, password, role, email) VALUES (2, 'user1', '$2a$12$Hadb98Ixnm1cMsew9oEBkOaDl.2QxSF6YfNXv45vSNDR9iihJWgWq', 'USER', 'user1@bank.example.com');
INSERT OR IGNORE INTO USERS (id, username, password, role, email) VALUES (3, 'user2', '$2a$12$dBz0C6zcqFuyHtcfw4/iHeutVfxl7.9D6VR1HeuYvuGzltLYrA9tO', 'USER', 'user2@bank.example.com');

INSERT OR IGNORE INTO ACCOUNTS (id, user_id, account_number, balance) VALUES (1, 1, 'ADMIN001', 10000.00);
INSERT OR IGNORE INTO ACCOUNTS (id, user_id, account_number, balance) VALUES (2, 2, 'ACC1001', 5000.00);
INSERT OR IGNORE INTO ACCOUNTS (id, user_id, account_number, balance) VALUES (3, 2, 'ACC1002', 2500.00);
INSERT OR IGNORE INTO ACCOUNTS (id, user_id, account_number, balance) VALUES (4, 3, 'ACC2001', 7500.00);

INSERT OR IGNORE INTO TRANSACTIONS (id, from_account, to_account, amount, description) VALUES (1, 2, 4, 100.00, 'Payment for services');
INSERT OR IGNORE INTO TRANSACTIONS (id, from_account, to_account, amount, description) VALUES (2, 4, 2, 50.00, 'Refund');
INSERT OR IGNORE INTO TRANSACTIONS (id, from_account, to_account, amount, description) VALUES (3, 2, 3, 200.00, 'Transfer between own accounts');
INSERT OR IGNORE INTO TRANSACTIONS (id, from_account, to_account, amount, description) VALUES (4, 1, 2, 500.00, 'Admin credit');
