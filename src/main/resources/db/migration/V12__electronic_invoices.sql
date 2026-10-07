CREATE TABLE app.sri_config (
 company_id UUID NOT NULL, branch_id UUID NOT NULL, environment SMALLINT NOT NULL CHECK(environment IN(1,2)),
 emission_point VARCHAR(3) NOT NULL CHECK(emission_point ~ '^[0-9]{3}$'),
 matrix_address VARCHAR(300) NOT NULL, branch_address VARCHAR(300) NOT NULL,
 accounting_required BOOLEAN NOT NULL, provider_ruc VARCHAR(13) NOT NULL CHECK(provider_ruc ~ '^[0-9]{13}$'),
 PRIMARY KEY(company_id,branch_id,environment),
 FOREIGN KEY(branch_id,company_id) REFERENCES app.branches(id,company_id)
);
CREATE TABLE app.sri_certificates (
 company_id UUID PRIMARY KEY REFERENCES app.companies(id),
 encrypted_bundle BYTEA NOT NULL, updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE app.sri_sequences (
 company_id UUID NOT NULL, branch_id UUID NOT NULL, environment SMALLINT NOT NULL CHECK(environment IN(1,2)),
 emission_point VARCHAR(3) NOT NULL, next_value BIGINT NOT NULL CHECK(next_value BETWEEN 1 AND 999999999),
 PRIMARY KEY(company_id,branch_id,environment,emission_point),
 FOREIGN KEY(branch_id,company_id) REFERENCES app.branches(id,company_id)
);
CREATE TABLE app.electronic_invoices (
 id UUID PRIMARY KEY, company_id UUID NOT NULL, branch_id UUID NOT NULL, sale_id UUID NOT NULL,
 environment SMALLINT NOT NULL CHECK(environment IN(1,2)), emission_point VARCHAR(3) NOT NULL,
 sequence BIGINT NOT NULL CHECK(sequence BETWEEN 1 AND 999999999), access_key VARCHAR(49) NOT NULL UNIQUE,
 status VARCHAR(24) NOT NULL CHECK(status IN('GENERATED','SIGNED','RECEIVED','AUTHORIZED','REJECTED','RETRY_PENDING')),
 generated_xml TEXT NOT NULL, signed_xml TEXT, authorization_xml TEXT,
 attempts INTEGER NOT NULL DEFAULT 0 CHECK(attempts>=0), next_attempt TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(branch_id,company_id) REFERENCES app.branches(id,company_id),
 FOREIGN KEY(sale_id,company_id) REFERENCES app.business_documents(id,company_id),
 UNIQUE(sale_id,environment), UNIQUE(company_id,branch_id,environment,emission_point,sequence), UNIQUE(id,company_id)
);
CREATE TABLE app.sri_attempts (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 company_id UUID NOT NULL, invoice_id UUID NOT NULL, phase VARCHAR(20) NOT NULL,
 response_xml TEXT, outcome VARCHAR(40) NOT NULL, occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(invoice_id,company_id) REFERENCES app.electronic_invoices(id,company_id)
);
CREATE INDEX idx_sri_retry ON app.electronic_invoices(status,next_attempt);
CREATE INDEX idx_sri_company_branch ON app.electronic_invoices(company_id,branch_id,created_at,id);
