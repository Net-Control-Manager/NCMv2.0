-- Authenticator apps (spec A2.1 AC9, AC10). account_name is user:<id> or admin:<id>.
-- The secret is encrypted with NCM_TOTP_ENCRYPTION_KEY before it is stored.
-- An account can have one active secret, and one that waits for its first right code. So the old app
-- keeps working until the new one is confirmed.
CREATE TABLE totp_secret (
  account_name text NOT NULL,
  is_active boolean NOT NULL,
  nonce bytea NOT NULL,
  ciphertext bytea NOT NULL,
  -- The 30-second step of the last accepted code. Only a later one is accepted, so no code works twice.
  last_used_step bigint,
  PRIMARY KEY (account_name, is_active)
);

-- One-use recovery codes (spec A2.1 AC11). A used code's row is deleted.
CREATE TABLE recovery_code (
  account_name text NOT NULL,
  code_hash text NOT NULL,
  PRIMARY KEY (account_name, code_hash)
);
