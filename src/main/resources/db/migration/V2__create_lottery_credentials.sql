CREATE TABLE lottery_credentials (
    user_id BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    ciphertext BYTEA NOT NULL,
    iv BYTEA NOT NULL,
    key_version INTEGER NOT NULL,
    consented_at TIMESTAMP WITH TIME ZONE NOT NULL
);
