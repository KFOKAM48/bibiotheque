-- PostgreSQL: insérer les rôles et le compte admin par défaut
INSERT INTO role (role_name) VALUES ('Admin'), ('User')
    ON CONFLICT (role_name) DO NOTHING;

INSERT INTO users (user_id, username, name, password)
VALUES (1, 'admin', 'Administrateur',
        '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696')
    ON CONFLICT (user_id) DO NOTHING;

INSERT INTO user_role (user_id, role_id)
VALUES (1, (SELECT role_id FROM role WHERE role_name = 'Admin'))
    ON CONFLICT DO NOTHING;
