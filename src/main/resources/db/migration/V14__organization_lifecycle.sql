ALTER TABLE app.companies ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE app.branches ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
INSERT INTO app.permissions(id,code,name) VALUES('b46f6500-2000-4000-8000-000000000001','company:write','Manage company lifecycle');
INSERT INTO app.role_permissions(role_id,permission_id) SELECT r.id,p.id FROM app.roles r CROSS JOIN app.permissions p WHERE r.code='COMPANY_ADMIN' AND p.code='company:write';
INSERT INTO app.role_permissions(role_id,permission_id) SELECT r.id,p.id FROM app.roles r CROSS JOIN app.permissions p WHERE r.code IN('CATALOG_MANAGER','STOCK_MANAGER','PURCHASER','SALES_OPERATOR','CASHIER','SRI_OPERATOR','REPORT_VIEWER') AND p.code IN('company:read','branch:read');
CREATE TABLE app.company_invitations (
 id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES app.companies(id),
 email VARCHAR(254) NOT NULL, invited_by UUID NOT NULL REFERENCES app.users(id),
 expires_at TIMESTAMPTZ NOT NULL, accepted_at TIMESTAMPTZ, revoked BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_invitation_email ON app.company_invitations(email,expires_at);
