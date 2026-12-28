-- Whether a User gets 2FA codes by email (spec A2.2 AC12). Admins never do (AC5).
ALTER TABLE user_account ADD COLUMN uses_email_codes boolean NOT NULL DEFAULT false;

-- The latest 2FA code emailed to each account (spec A2.1 AC12). account_name is user:<id>.
-- One row per account, so a new code replaces the old one. A used code's row is deleted.
CREATE TABLE email_code (
  account_name text PRIMARY KEY,
  -- A salted password hash: a plain hash of so short a code can be reversed at once.
  code_hash text NOT NULL,
  attempts int NOT NULL DEFAULT 0,
  expires_at timestamptz NOT NULL
);
