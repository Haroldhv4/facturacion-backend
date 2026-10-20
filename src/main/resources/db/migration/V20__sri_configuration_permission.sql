-- Operating invoices must not grant authority to replace the company's signing key.
INSERT INTO app.permissions(id,code,name)
VALUES(gen_random_uuid(),'sri:configure','Manage SRI fiscal configuration and certificate')
ON CONFLICT(code) DO NOTHING;
INSERT INTO app.role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM app.roles r CROSS JOIN app.permissions p
WHERE r.code='COMPANY_ADMIN' AND p.code='sri:configure'
ON CONFLICT DO NOTHING;
