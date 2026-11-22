-- User (supertype) và chuyên biệt hóa Customer / Staff theo EERD.
-- Chuyên biệt hóa toàn phần, loại trừ (d): mỗi user thuộc đúng một subtype, quyết định bởi users.role.
-- Tính loại trừ được ép ở DB bằng khóa ngoại (user_id, role) -> users(id, role) cùng CHECK trên role của subtype;
-- tính toàn phần do service đảm bảo (tạo user luôn tạo kèm dòng subtype trong cùng transaction).

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('CUSTOMER', 'STAFF', 'OWNER')),
    CONSTRAINT uk_users_id_role UNIQUE (id, role)
);

CREATE TABLE IF NOT EXISTS customers (
    user_id UUID PRIMARY KEY,
    role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER' CHECK (role = 'CUSTOMER'),
    phone VARCHAR(30),
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id, role) REFERENCES users(id, role) ON DELETE CASCADE
);

-- Thuộc tính đa trị, phức hợp "addresses" của Customer.
CREATE TABLE IF NOT EXISTS customer_addresses (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
    street VARCHAR(255) NOT NULL,
    ward VARCHAR(120) NOT NULL,
    province VARCHAR(120) NOT NULL
);
CREATE INDEX IF NOT EXISTS customer_addresses_customer_idx ON customer_addresses(customer_id);

CREATE TABLE IF NOT EXISTS staff (
    user_id UUID PRIMARY KEY,
    role VARCHAR(20) NOT NULL CHECK (role IN ('STAFF', 'OWNER')),
    CONSTRAINT fk_staff_user FOREIGN KEY (user_id, role) REFERENCES users(id, role) ON DELETE CASCADE
);

-- Thuộc tính đa trị "permissions" của Staff.
CREATE TABLE IF NOT EXISTS staff_permissions (
    staff_id UUID NOT NULL REFERENCES staff(user_id) ON DELETE CASCADE,
    permission VARCHAR(60) NOT NULL,
    PRIMARY KEY (staff_id, permission)
);
