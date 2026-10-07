CREATE TABLE app.suppliers (
 id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES app.companies(id),
 identification_type VARCHAR(20) NOT NULL, identification VARCHAR(30) NOT NULL,
 legal_name VARCHAR(300) NOT NULL, email VARCHAR(254), phone VARCHAR(40), address VARCHAR(500),
 active BOOLEAN NOT NULL DEFAULT TRUE, version BIGINT NOT NULL DEFAULT 0,
 UNIQUE(company_id,identification_type,identification), UNIQUE(id,company_id)
);
ALTER TABLE app.warehouses ADD CONSTRAINT uq_warehouse_branch UNIQUE(id,company_id,branch_id);
CREATE TABLE app.business_documents (
 id UUID PRIMARY KEY, company_id UUID NOT NULL, branch_id UUID NOT NULL, warehouse_id UUID NOT NULL,
 kind VARCHAR(10) NOT NULL CHECK(kind IN ('PURCHASE','QUOTE','ORDER','SALE')),
 status VARCHAR(24) NOT NULL CHECK(status IN ('DRAFT','CONFIRMED','PARTIALLY_RECEIVED','RECEIVED','CANCELLED','CONVERTED')),
 customer_id UUID, supplier_id UUID, source_id UUID UNIQUE,
 document_date DATE NOT NULL, net NUMERIC(18,2) NOT NULL CHECK(net>=0),
 tax NUMERIC(18,2) NOT NULL CHECK(tax>=0), total NUMERIC(18,2) NOT NULL CHECK(total>=0),
 paid NUMERIC(18,2) NOT NULL DEFAULT 0 CHECK(paid>=0 AND paid<=total),
 party_snapshot JSONB NOT NULL, version BIGINT NOT NULL DEFAULT 0,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(branch_id,company_id) REFERENCES app.branches(id,company_id),
 FOREIGN KEY(warehouse_id,company_id,branch_id) REFERENCES app.warehouses(id,company_id,branch_id),
 FOREIGN KEY(customer_id,company_id) REFERENCES app.customers(id,company_id),
 FOREIGN KEY(supplier_id,company_id) REFERENCES app.suppliers(id,company_id),
 UNIQUE(id,company_id),
 CHECK((kind='PURCHASE' AND supplier_id IS NOT NULL AND customer_id IS NULL) OR
       (kind<>'PURCHASE' AND customer_id IS NOT NULL AND supplier_id IS NULL))
);
ALTER TABLE app.business_documents ADD CONSTRAINT fk_document_source FOREIGN KEY(source_id,company_id) REFERENCES app.business_documents(id,company_id);
CREATE INDEX idx_documents_company_branch ON app.business_documents(company_id,branch_id,kind,document_date,id);
CREATE TABLE app.document_lines (
 id UUID PRIMARY KEY, company_id UUID NOT NULL, document_id UUID NOT NULL, product_id UUID NOT NULL,
 sku VARCHAR(50) NOT NULL, description VARCHAR(300) NOT NULL, product_kind VARCHAR(10) NOT NULL,
 quantity NUMERIC(18,6) NOT NULL CHECK(quantity>0), unit_price NUMERIC(18,6) NOT NULL CHECK(unit_price>=0),
 discount NUMERIC(18,2) NOT NULL CHECK(discount>=0), net NUMERIC(18,2) NOT NULL CHECK(net>=0),
 tax NUMERIC(18,2) NOT NULL CHECK(tax>=0), total NUMERIC(18,2) NOT NULL CHECK(total>=0),
 taxes JSONB NOT NULL, received NUMERIC(18,6) NOT NULL DEFAULT 0 CHECK(received>=0 AND received<=quantity),
 FOREIGN KEY(document_id,company_id) REFERENCES app.business_documents(id,company_id),
 FOREIGN KEY(product_id,company_id) REFERENCES app.products(id,company_id),
 UNIQUE(document_id,product_id), UNIQUE(id,company_id)
);
CREATE INDEX idx_document_lines_document ON app.document_lines(company_id,document_id);
CREATE TABLE app.purchase_receipts (
 id UUID PRIMARY KEY, company_id UUID NOT NULL, document_id UUID NOT NULL,
 actor_id UUID NOT NULL REFERENCES app.users(id), occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(document_id,company_id) REFERENCES app.business_documents(id,company_id), UNIQUE(id,company_id)
);
CREATE TABLE app.purchase_receipt_lines (
 receipt_id UUID NOT NULL, company_id UUID NOT NULL, line_id UUID NOT NULL, quantity NUMERIC(18,6) NOT NULL CHECK(quantity>0),
 PRIMARY KEY(receipt_id,line_id), FOREIGN KEY(receipt_id,company_id) REFERENCES app.purchase_receipts(id,company_id),
 FOREIGN KEY(line_id,company_id) REFERENCES app.document_lines(id,company_id)
);
