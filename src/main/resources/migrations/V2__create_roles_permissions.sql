-- V1 is empty in the current project resources. Keep this guard so fresh and
-- already-created databases both have the users table before RBAC is applied.
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(255),
    role VARCHAR(32),
    created_at TIMESTAMPTZ,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE roles (
    code VARCHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE permissions (
    code VARCHAR(64) PRIMARY KEY,
    description VARCHAR(255) NOT NULL
);

CREATE TABLE role_permissions (
    role_code VARCHAR(32) NOT NULL,
    permission_code VARCHAR(64) NOT NULL,
    CONSTRAINT pk_role_permissions PRIMARY KEY (role_code, permission_code),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_code) REFERENCES roles(code) ON DELETE CASCADE,
    CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_code) REFERENCES permissions(code) ON DELETE CASCADE
);

INSERT INTO roles (code, name) VALUES
    ('CUSTOMER', 'Customer'),
    ('STAFF', 'Staff'),
    ('ADMIN', 'Administrator');

INSERT INTO permissions (code, description) VALUES
    ('MOVIE_READ', 'View movies'),
    ('SCHEDULE_READ', 'View schedules'),
    ('SEAT_READ', 'View seats'),
    ('BOOKING_HOLD', 'Hold seats'),
    ('PAYMENT_CREATE', 'Create a payment for own booking'),
    ('TICKET_READ_OWN', 'View own tickets'),
    ('TICKET_VERIFY', 'Verify tickets'),
    ('MOVIE_MANAGE', 'Manage movies'),
    ('ROOM_MANAGE', 'Manage rooms'),
    ('SCHEDULE_MANAGE', 'Manage schedules');

INSERT INTO role_permissions (role_code, permission_code)
SELECT role_code, permission_code
FROM (VALUES
    ('CUSTOMER', 'MOVIE_READ'), ('CUSTOMER', 'SCHEDULE_READ'), ('CUSTOMER', 'SEAT_READ'),
    ('CUSTOMER', 'BOOKING_HOLD'), ('CUSTOMER', 'PAYMENT_CREATE'), ('CUSTOMER', 'TICKET_READ_OWN'),
    ('STAFF', 'MOVIE_READ'), ('STAFF', 'SCHEDULE_READ'), ('STAFF', 'SEAT_READ'), ('STAFF', 'TICKET_VERIFY'),
    ('ADMIN', 'MOVIE_READ'), ('ADMIN', 'SCHEDULE_READ'), ('ADMIN', 'SEAT_READ'),
    ('ADMIN', 'MOVIE_MANAGE'), ('ADMIN', 'ROOM_MANAGE'), ('ADMIN', 'SCHEDULE_MANAGE')
) AS assignments(role_code, permission_code);

UPDATE users SET role = upper(role) WHERE role IS NOT NULL;
UPDATE users SET role = 'CUSTOMER' WHERE role IS NULL OR role NOT IN ('CUSTOMER', 'STAFF', 'ADMIN');
ALTER TABLE users ALTER COLUMN role SET DEFAULT 'CUSTOMER';
ALTER TABLE users ALTER COLUMN role SET NOT NULL;
ALTER TABLE users ADD CONSTRAINT fk_users_role FOREIGN KEY (role) REFERENCES roles(code);
