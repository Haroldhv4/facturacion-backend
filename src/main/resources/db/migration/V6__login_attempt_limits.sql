CREATE TABLE app.login_attempts (
    identity_hash CHAR(64) PRIMARY KEY,
    attempts INTEGER NOT NULL CHECK(attempts > 0),
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_login_attempts_expiry ON app.login_attempts(expires_at);
