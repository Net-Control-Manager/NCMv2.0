-- Admin accounts (spec A2.2 §3.1). Separate from User accounts, so the same email may be in both.
-- The authenticator app is in totp_secret, under the account name admin:<id>.
CREATE TABLE admin_account (
  id uuid PRIMARY KEY,
  -- Without spaces around it and in small letters, so one address can't have two accounts.
  email text NOT NULL UNIQUE,
  password_hash text NOT NULL,
  -- Empty until the Admin enters them at the first login.
  first_name text,
  last_name text,
  phone_number text,
  version bigint NOT NULL DEFAULT 0
);
