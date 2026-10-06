CREATE TABLE app.customers (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES app.companies(id),
    person_type VARCHAR(20) NOT NULL CHECK(person_type IN ('NATURAL','LEGAL')),
    identification_type VARCHAR(20) NOT NULL CHECK(identification_type IN ('RUC','CEDULA','PASSPORT','FOREIGN')),
    identification VARCHAR(30) NOT NULL,
    legal_name VARCHAR(300) NOT NULL,
    trade_name VARCHAR(300),
    email VARCHAR(254),
    phone VARCHAR(40),
    address VARCHAR(500),
    status VARCHAR(20) NOT NULL CHECK(status IN ('ACTIVE','INACTIVE')),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    UNIQUE(company_id,identification_type,identification),
    UNIQUE(id,company_id)
);
CREATE INDEX idx_customers_company_name ON app.customers(company_id,legal_name,id);
INSERT INTO app.permissions(id,code,name) VALUES
('10000000-0000-0000-0000-000000000005','customer:read','Read customers'),
('10000000-0000-0000-0000-000000000006','customer:write','Manage customers');
INSERT INTO app.role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM app.roles r CROSS JOIN app.permissions p
WHERE r.code='COMPANY_ADMIN' AND p.code IN ('customer:read','customer:write');
