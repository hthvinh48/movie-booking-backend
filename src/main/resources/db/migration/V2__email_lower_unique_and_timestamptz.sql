-- Email không phân biệt hoa thường
CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));

-- Đổi sang TIMESTAMPTZ để tránh lệch múi giờ (dữ liệu cũ coi như UTC)
ALTER TABLE users
ALTER COLUMN created_at TYPE TIMESTAMPTZ
    USING created_at AT TIME ZONE 'UTC';