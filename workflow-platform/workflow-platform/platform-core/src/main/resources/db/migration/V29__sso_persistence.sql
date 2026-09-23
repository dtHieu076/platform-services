CREATE TABLE sso_configurations (
    id              UUID          PRIMARY KEY,
    provider        VARCHAR(50)   NOT NULL,
    issuer_url      VARCHAR(2048) NOT NULL,
    client_id       VARCHAR(255)  NOT NULL,
    client_secret   TEXT          NOT NULL,
    redirect_uri    VARCHAR(2048) NOT NULL,
    enabled         BOOLEAN       NOT NULL DEFAULT FALSE,
    updated_at      TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_sso_configurations_updated_at
    ON sso_configurations (updated_at DESC);


CREATE TABLE sso_login_states (
    id              UUID          PRIMARY KEY,
    state           VARCHAR(255)  NOT NULL,
    pkce_verifier   VARCHAR(255)  NOT NULL,
    pkce_challenge  VARCHAR(255)  NOT NULL,
    redirect_uri    VARCHAR(2048) NOT NULL,
    expires_at      TIMESTAMPTZ   NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL,

    CONSTRAINT uq_sso_login_states_state UNIQUE (state)
);

CREATE INDEX idx_sso_login_states_expires_at
    ON sso_login_states (expires_at);