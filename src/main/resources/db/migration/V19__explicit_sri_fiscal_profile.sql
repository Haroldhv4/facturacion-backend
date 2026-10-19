-- Do not infer any company's tax registration from pre-existing configuration.
ALTER TABLE app.sri_config
 ADD COLUMN fiscal_profile VARCHAR(50),
 ADD COLUMN fiscal_valid_from DATE,
 ADD COLUMN fiscal_valid_to DATE,
 ADD CONSTRAINT ck_sri_fiscal_profile CHECK (
  (fiscal_profile IS NULL AND fiscal_valid_from IS NULL AND fiscal_valid_to IS NULL)
  OR (fiscal_profile IS NOT NULL AND fiscal_profile='GENERAL_NON_SPECIAL_NON_WITHHOLDING'
      AND fiscal_valid_from IS NOT NULL
      AND (fiscal_valid_to IS NULL OR fiscal_valid_to>=fiscal_valid_from))
 );
