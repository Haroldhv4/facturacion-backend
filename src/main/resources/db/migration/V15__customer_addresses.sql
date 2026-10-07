CREATE TABLE app.customer_addresses (
 id UUID PRIMARY KEY, company_id UUID NOT NULL, customer_id UUID NOT NULL,
 label VARCHAR(80) NOT NULL, address VARCHAR(500) NOT NULL, city VARCHAR(150),
 province VARCHAR(150), country_code VARCHAR(2) NOT NULL CHECK(country_code ~ '^[A-Z]{2}$'),
 postal_code VARCHAR(20), active BOOLEAN NOT NULL DEFAULT TRUE,
 version BIGINT NOT NULL DEFAULT 0,
 FOREIGN KEY(customer_id,company_id) REFERENCES app.customers(id,company_id),
 UNIQUE(company_id,customer_id,label)
);
CREATE INDEX idx_customer_addresses_owner ON app.customer_addresses(company_id,customer_id);
