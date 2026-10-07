INSERT INTO app.roles(id,code,name) VALUES('b46f6500-1000-4000-8000-000000000008','AUDITOR','Scoped auditor');
INSERT INTO app.role_permissions(role_id,permission_id) SELECT r.id,p.id FROM app.roles r CROSS JOIN app.permissions p WHERE r.code='AUDITOR' AND p.code IN('audit:read','report:read','company:read','branch:read');
CREATE INDEX idx_audit_branch_time ON app.audit_events(company_id,branch_id,occurred_at,id);
