-- Seed cleanup: Remove orphaned roles (not linked to any user via user_role)
-- This runs before the CommandLineRunner seed data

-- Delete roles that have no user linked to them via user_role
DELETE FROM role r
WHERE r.role_id NOT IN (SELECT DISTINCT ur.role_id FROM user_role ur);
