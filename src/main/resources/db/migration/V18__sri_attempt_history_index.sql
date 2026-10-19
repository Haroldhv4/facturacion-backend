-- Supports tenant-scoped, stable newest-first diagnostic pagination.
CREATE INDEX idx_sri_attempt_history ON app.sri_attempts(company_id,invoice_id,id DESC);
