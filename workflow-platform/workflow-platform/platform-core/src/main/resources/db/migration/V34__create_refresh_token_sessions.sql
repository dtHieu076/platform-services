CREATE TABLE refresh_token_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    family_id UUID NOT NULL,
    parent_token_id UUID NULL REFERENCES refresh_token_sessions(id),
    replaced_by_token_id UUID NULL REFERENCES refresh_token_sessions(id),
    issued_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    absolute_expires_at TIMESTAMPTZ NOT NULL,
    rotated_at TIMESTAMPTZ NULL,
    revoked_at TIMESTAMPTZ NULL,
    revocation_reason VARCHAR(100) NULL,
    created_ip VARCHAR(64) NULL,
    user_agent VARCHAR(512) NULL
);
CREATE INDEX idx_refresh_token_sessions_user_id ON refresh_token_sessions(user_id);
CREATE INDEX idx_refresh_token_sessions_family_id ON refresh_token_sessions(family_id);
CREATE INDEX idx_refresh_token_sessions_expires_at ON refresh_token_sessions(expires_at);
CREATE INDEX idx_refresh_token_sessions_user_active ON refresh_token_sessions(user_id, revoked_at);
