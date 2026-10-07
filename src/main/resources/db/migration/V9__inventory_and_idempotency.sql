CREATE TABLE app.operation_keys (
 company_id UUID NOT NULL REFERENCES app.companies(id), request_id UUID NOT NULL,
 operation VARCHAR(80) NOT NULL, request_hash CHAR(64) NOT NULL, result_id UUID,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(company_id,request_id)
);
CREATE TABLE app.warehouses (
 id UUID PRIMARY KEY, company_id UUID NOT NULL, branch_id UUID NOT NULL,
 code VARCHAR(40) NOT NULL, name VARCHAR(150) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 FOREIGN KEY(branch_id,company_id) REFERENCES app.branches(id,company_id),
 UNIQUE(company_id,branch_id,code), UNIQUE(id,company_id)
);
CREATE TABLE app.stock (
 company_id UUID NOT NULL, warehouse_id UUID NOT NULL, product_id UUID NOT NULL,
 quantity NUMERIC(18,6) NOT NULL DEFAULT 0 CHECK(quantity>=0),
 average_cost NUMERIC(18,6) NOT NULL DEFAULT 0 CHECK(average_cost>=0),
 PRIMARY KEY(warehouse_id,product_id),
 FOREIGN KEY(warehouse_id,company_id) REFERENCES app.warehouses(id,company_id),
 FOREIGN KEY(product_id,company_id) REFERENCES app.products(id,company_id)
);
CREATE TABLE app.inventory_movements (
 ledger_sequence BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
 id UUID PRIMARY KEY, company_id UUID NOT NULL, warehouse_id UUID NOT NULL, product_id UUID NOT NULL,
 operation_id UUID NOT NULL, quantity NUMERIC(18,6) NOT NULL CHECK(quantity<>0),
 balance NUMERIC(18,6) NOT NULL CHECK(balance>=0), unit_cost NUMERIC(18,6) NOT NULL CHECK(unit_cost>=0),
 reason VARCHAR(300) NOT NULL, actor_id UUID NOT NULL REFERENCES app.users(id),
 occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(warehouse_id,company_id) REFERENCES app.warehouses(id,company_id),
 FOREIGN KEY(product_id,company_id) REFERENCES app.products(id,company_id), UNIQUE(id,company_id)
);
CREATE INDEX idx_movements_kardex ON app.inventory_movements(company_id,warehouse_id,product_id,occurred_at,id);
CREATE INDEX idx_movements_operation ON app.inventory_movements(company_id,operation_id);
