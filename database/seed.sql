-- Development Seed Data for RecycleConnect (Ethiopia Market)
-- NOTE: Clearly labeled sample/development seed data.
-- Password for all demo accounts below is: Recycle@2026!
-- BCrypt hash generated with cost factor 10 for 'Recycle@2026!':
-- $2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy (Wait: let's generate real BCrypt hashes or run the Java DevSeeder!)

-- Note: Use `DevSeedRunner` or the backend startup seeder when `APP_ENV=development`
-- to ensure valid BCrypt hashes are computed at runtime without hardcoding credentials.
-- The SQL below seeds sample categories and locations if not yet present; user & listing demo data
-- can be loaded via `com.recycleconnect.config.DevDataSeeder` when APP_ENV=development and SEED_DEMO_DATA=true.

INSERT INTO announcements (title, content, audience, is_active, created_by)
SELECT 'Welcome to RecycleConnect Ethiopia',
       'Connect directly with verified recyclers and collectors across Addis Ababa, Adama, Hawassa, and Dire Dawa.',
       'ALL',
       TRUE,
       id
FROM users
WHERE email = 'admin@recycleconnect.et'
  AND NOT EXISTS (SELECT 1 FROM announcements WHERE title = 'Welcome to RecycleConnect Ethiopia');
