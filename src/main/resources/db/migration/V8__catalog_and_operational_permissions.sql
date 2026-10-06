CREATE TABLE app.categories (
 id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES app.companies(id),
 code VARCHAR(40) NOT NULL, name VARCHAR(150) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 UNIQUE(company_id,code), UNIQUE(id,company_id)
);
CREATE TABLE app.units (
 id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES app.companies(id),
 code VARCHAR(40) NOT NULL, name VARCHAR(150) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 UNIQUE(company_id,code), UNIQUE(id,company_id)
);
CREATE TABLE app.tax_rates (
 id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES app.companies(id),
 code VARCHAR(40) NOT NULL, name VARCHAR(150) NOT NULL,
 sri_tax_code VARCHAR(10) NOT NULL, sri_percentage_code VARCHAR(10) NOT NULL,
 rate NUMERIC(7,4) NOT NULL CHECK(rate>=0 AND rate<=100),
 valid_from DATE NOT NULL, valid_to DATE, CHECK(valid_to IS NULL OR valid_to>=valid_from),
 UNIQUE(company_id,code,valid_from), UNIQUE(id,company_id)
);
CREATE TABLE app.products (
 id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES app.companies(id),
 sku VARCHAR(50) NOT NULL, name VARCHAR(300) NOT NULL,
 kind VARCHAR(10) NOT NULL CHECK(kind IN ('PRODUCT','SERVICE')),
 category_id UUID NOT NULL, unit_id UUID NOT NULL,
 price NUMERIC(18,6) NOT NULL CHECK(price>=0), active BOOLEAN NOT NULL DEFAULT TRUE,
 version BIGINT NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(category_id,company_id) REFERENCES app.categories(id,company_id),
 FOREIGN KEY(unit_id,company_id) REFERENCES app.units(id,company_id),
 UNIQUE(company_id,sku), UNIQUE(id,company_id)
);
CREATE INDEX idx_products_company_name ON app.products(company_id,name,id);
CREATE TABLE app.product_taxes (
 product_id UUID NOT NULL, tax_rate_id UUID NOT NULL, company_id UUID NOT NULL,
 PRIMARY KEY(product_id,tax_rate_id),
 FOREIGN KEY(product_id,company_id) REFERENCES app.products(id,company_id),
 FOREIGN KEY(tax_rate_id,company_id) REFERENCES app.tax_rates(id,company_id)
);
CREATE TABLE app.product_price_history (
 id UUID PRIMARY KEY, company_id UUID NOT NULL, product_id UUID NOT NULL,
 price NUMERIC(18,6) NOT NULL CHECK(price>=0), actor_id UUID NOT NULL REFERENCES app.users(id),
 occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(product_id,company_id) REFERENCES app.products(id,company_id)
);
ALTER TABLE app.audit_events ADD COLUMN branch_id UUID;
ALTER TABLE app.audit_events ADD COLUMN details JSONB NOT NULL DEFAULT '{}';
ALTER TABLE app.audit_events ADD CONSTRAINT fk_audit_branch_company FOREIGN KEY(branch_id,company_id) REFERENCES app.branches(id,company_id);

INSERT INTO app.permissions(id,code,name)
SELECT gen_random_uuid(),code,code FROM (VALUES
 ('branch:all'),('catalog:read'),('catalog:write'),('inventory:read'),('inventory:write'),
 ('purchase:read'),('purchase:write'),('commercial:read'),('commercial:write'),
 ('payment:read'),('payment:write'),('report:read'),('sri:read'),('sri:write'),('audit:read')
) p(code) ON CONFLICT(code) DO NOTHING;
INSERT INTO app.role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM app.roles r CROSS JOIN app.permissions p WHERE r.code='COMPANY_ADMIN'
ON CONFLICT DO NOTHING;
