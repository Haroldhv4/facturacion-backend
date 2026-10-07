CREATE TABLE app.payment_methods (
 id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES app.companies(id),
 code VARCHAR(40) NOT NULL, name VARCHAR(150) NOT NULL, sri_code VARCHAR(2) NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE, UNIQUE(company_id,code), UNIQUE(id,company_id)
);
CREATE TABLE app.payments (
 id UUID PRIMARY KEY, company_id UUID NOT NULL, document_id UUID NOT NULL, method_id UUID NOT NULL,
 amount NUMERIC(18,2) NOT NULL CHECK(amount>0), reference VARCHAR(200),
 status VARCHAR(10) NOT NULL CHECK(status IN ('POSTED','VOID')),
 actor_id UUID NOT NULL REFERENCES app.users(id), occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(document_id,company_id) REFERENCES app.business_documents(id,company_id),
 FOREIGN KEY(method_id,company_id) REFERENCES app.payment_methods(id,company_id), UNIQUE(id,company_id)
);
CREATE INDEX idx_payments_document ON app.payments(company_id,document_id,occurred_at,id);
