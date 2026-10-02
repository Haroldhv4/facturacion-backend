CREATE TABLE app.companies (
    id UUID PRIMARY KEY,
    ruc VARCHAR(13) NOT NULL,
    legal_name VARCHAR(200) NOT NULL,
    trade_name VARCHAR(200),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_companies_ruc UNIQUE (ruc),
    CONSTRAINT ck_companies_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE app.branches (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    code VARCHAR(3) NOT NULL,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(300),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_branches_company
        FOREIGN KEY (company_id) REFERENCES app.companies (id),
    CONSTRAINT uq_branches_company_code UNIQUE (company_id, code),
    CONSTRAINT ck_branches_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_branches_company_id ON app.branches (company_id);
