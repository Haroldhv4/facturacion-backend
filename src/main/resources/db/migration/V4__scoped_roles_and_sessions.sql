-- Preserve legacy global grants: they deliberately confer no company permissions.
CREATE TABLE app.company_user_roles (
    user_id UUID NOT NULL,
    company_id UUID NOT NULL,
    role_id UUID NOT NULL REFERENCES app.roles(id),
    PRIMARY KEY (user_id, company_id, role_id),
    FOREIGN KEY (user_id, company_id) REFERENCES app.user_companies(user_id, company_id)
);
CREATE INDEX idx_company_user_roles_company ON app.company_user_roles(company_id);

CREATE UNIQUE INDEX uq_users_email_normalized ON app.users(lower(trim(email)));

INSERT INTO app.permissions(id, code, name) VALUES
('10000000-0000-0000-0000-000000000001', 'company:read', 'Read company'),
('10000000-0000-0000-0000-000000000002', 'branch:read', 'Read branches'),
('10000000-0000-0000-0000-000000000003', 'branch:write', 'Manage branches'),
('10000000-0000-0000-0000-000000000004', 'user:manage', 'Manage company members')
ON CONFLICT (code) DO NOTHING;
INSERT INTO app.roles(id, code, name) VALUES
('20000000-0000-0000-0000-000000000001', 'COMPANY_ADMIN', 'Company administrator')
ON CONFLICT (code) DO NOTHING;
INSERT INTO app.role_permissions(role_id, permission_id)
SELECT r.id, p.id FROM app.roles r CROSS JOIN app.permissions p
WHERE r.code = 'COMPANY_ADMIN' AND p.code IN
('company:read','branch:read','branch:write','user:manage')
ON CONFLICT DO NOTHING;

CREATE TABLE app.auth_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app.users(id),
    access_hash CHAR(64) NOT NULL UNIQUE,
    access_expires_at TIMESTAMPTZ NOT NULL,
    refresh_expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_auth_sessions_user ON app.auth_sessions(user_id);
CREATE TABLE app.refresh_tokens (
    token_hash CHAR(64) PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES app.auth_sessions(id),
    consumed BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX idx_refresh_tokens_session ON app.refresh_tokens(session_id);

CREATE TABLE app.audit_events (
    id UUID PRIMARY KEY,
    actor_id UUID REFERENCES app.users(id),
    company_id UUID REFERENCES app.companies(id),
    operation VARCHAR(100) NOT NULL,
    entity_id UUID,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_audit_company_time ON app.audit_events(company_id, occurred_at);
