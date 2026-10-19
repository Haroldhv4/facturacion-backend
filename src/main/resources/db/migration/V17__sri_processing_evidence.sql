-- Additive only: historical artifacts and numbering remain intact.
ALTER TABLE app.electronic_invoices
 ADD COLUMN processing_started_by UUID REFERENCES app.users(id),
 ADD COLUMN processing_started_at TIMESTAMPTZ,
 ADD COLUMN authorization_number VARCHAR(49),
 ADD COLUMN authorized_at TIMESTAMPTZ;
-- Historical pending jobs require an explicit /process call to establish the initiator.
-- Do not invent an initiator from the invoice creator or unverified authorization data.
CREATE INDEX idx_sri_started_retry ON app.electronic_invoices(next_attempt,id)
 WHERE processing_started_by IS NOT NULL AND status IN ('SIGNED','RECEIVED','RETRY_PENDING');
