-- ===============================
-- Initialize Default Users
-- ===============================
-- Default credentials for testing:
-- Admin: username="admin", password="Nyati254@"
-- Developer: username="smarteq", password="Nyati254@Felix"

USE mpesa_cloud;

-- Bcrypt hashes generated from plaintext passwords
-- admin / Nyati254@: $2a$10$pGzPeHfXqxmPKfYe9YzPF.JhKBCLxOgkfCNtIZ5p6ZJ3lZkYw2M1K
-- smarteq / Nyati254@Felix: $2a$10$YQvDKvQs.XnGhxF3m6K4m.qb9b3J3Q4vJ2qL7w8nI.0VKvQKJy0nW

-- Insert Admin User
INSERT INTO users (username, password, full_name, email, role, is_active, is_locked, failed_login_attempts, created_at, updated_at)
VALUES (
  'admin',
  '$2a$10$pGzPeHfXqxmPKfYe9YzPF.JhKBCLxOgkfCNtIZ5p6ZJ3lZkYw2M1K',
  'Administrator',
  'admin@littlecayman.local',
  'ADMIN',
  true,
  false,
  0,
  NOW(),
  NOW()
) ON DUPLICATE KEY UPDATE password=VALUES(password), updated_at=NOW();

-- Insert Developer User
INSERT INTO users (username, password, full_name, email, role, is_active, is_locked, failed_login_attempts, created_at, updated_at)
VALUES (
  'smarteq',
  '$2a$10$YQvDKvQs.XnGhxF3m6K4m.qb9b3J3Q4vJ2qL7w8nI.0VKvQKJy0nW',
  'Developer User',
  'developer@littlecayman.local',
  'DEVELOPER',
  true,
  false,
  0,
  NOW(),
  NOW()
) ON DUPLICATE KEY UPDATE password=VALUES(password), updated_at=NOW();

-- ✓ Users initialized successfully!
SELECT '✓ Default Users Ready for Login' as status;
SELECT username, role, full_name, is_active FROM users WHERE role IN ('ADMIN', 'DEVELOPER');
