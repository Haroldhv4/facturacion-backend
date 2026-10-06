-- Fails transactionally if legacy assignments lack company membership; never invent grants.
ALTER TABLE app.branches ADD CONSTRAINT uq_branches_id_company UNIQUE(id,company_id);
ALTER TABLE app.user_branches ADD COLUMN company_id UUID;
UPDATE app.user_branches ub SET company_id=b.company_id FROM app.branches b WHERE b.id=ub.branch_id;
ALTER TABLE app.user_branches ALTER COLUMN company_id SET NOT NULL;
ALTER TABLE app.user_branches ADD CONSTRAINT fk_user_branches_membership
    FOREIGN KEY(user_id,company_id) REFERENCES app.user_companies(user_id,company_id);
ALTER TABLE app.user_branches ADD CONSTRAINT fk_user_branches_company_branch
    FOREIGN KEY(branch_id,company_id) REFERENCES app.branches(id,company_id);
CREATE INDEX idx_user_branches_membership ON app.user_branches(user_id,company_id);
