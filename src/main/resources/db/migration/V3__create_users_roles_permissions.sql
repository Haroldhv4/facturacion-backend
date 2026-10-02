CREATE TABLE app.users (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE app.roles (
    id UUID PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(300),
    CONSTRAINT uq_roles_code UNIQUE (code)
);

CREATE TABLE app.permissions (
    id UUID PRIMARY KEY,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(300),
    CONSTRAINT uq_permissions_code UNIQUE (code)
);

CREATE TABLE app.user_roles (
    user_id UUID NOT NULL,
    role_id UUID NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id) REFERENCES app.users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role
        FOREIGN KEY (role_id) REFERENCES app.roles (id) ON DELETE CASCADE
);

CREATE TABLE app.role_permissions (
    role_id UUID NOT NULL,
    permission_id UUID NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role
        FOREIGN KEY (role_id) REFERENCES app.roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permissions_permission
        FOREIGN KEY (permission_id) REFERENCES app.permissions (id) ON DELETE CASCADE
);

CREATE TABLE app.user_companies (
    user_id UUID NOT NULL,
    company_id UUID NOT NULL,
    PRIMARY KEY (user_id, company_id),
    CONSTRAINT fk_user_companies_user
        FOREIGN KEY (user_id) REFERENCES app.users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_companies_company
        FOREIGN KEY (company_id) REFERENCES app.companies (id) ON DELETE CASCADE
);

CREATE TABLE app.user_branches (
    user_id UUID NOT NULL,
    branch_id UUID NOT NULL,
    PRIMARY KEY (user_id, branch_id),
    CONSTRAINT fk_user_branches_user
        FOREIGN KEY (user_id) REFERENCES app.users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_branches_branch
        FOREIGN KEY (branch_id) REFERENCES app.branches (id) ON DELETE CASCADE
);

CREATE INDEX idx_user_companies_company_id ON app.user_companies (company_id);
CREATE INDEX idx_user_branches_branch_id ON app.user_branches (branch_id);
