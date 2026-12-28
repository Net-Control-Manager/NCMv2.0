-- User accounts (spec A2.2 §3.1). Separate from Admin accounts, so the same email may be in both.
CREATE TABLE user_account (
  id uuid PRIMARY KEY,
  -- Without spaces around it and in small letters, so one address can't have two accounts. A deleted
  -- account keeps its row, so its address can't sign up again (spec A2.2 AC16).
  email text NOT NULL UNIQUE,
  password_hash text NOT NULL,
  phone_number text,
  is_suspended boolean NOT NULL DEFAULT false,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0
);

-- Links in emails that work once (spec A2.2 §3.2). Only the hash of a link's token is stored, so a
-- leaked database or backup can't be used to open one. A used link's row is deleted.
CREATE TABLE one_use_link (
  token_hash text PRIMARY KEY,
  purpose text NOT NULL
    CHECK (purpose IN ('SIGN_UP', 'PASSWORD_RESET', 'EMAIL_CHANGE', 'ADMIN_INVITATION')),
  -- Who the link is for: an account name (user:<id> or admin:<id>), or the email address of someone
  -- who has no account yet.
  holder text NOT NULL,
  -- Only for EMAIL_CHANGE: the address the account gets.
  new_email text,
  expires_at timestamptz NOT NULL,
  CHECK ((purpose = 'EMAIL_CHANGE') = (new_email IS NOT NULL))
);

-- A new link replaces the earlier one. Not for sign-up: anyone can ask for that link, and could
-- otherwise keep cancelling someone else's.
CREATE UNIQUE INDEX one_use_link_latest_only_idx ON one_use_link (purpose, holder)
  WHERE purpose <> 'SIGN_UP';

CREATE INDEX one_use_link_expires_at_idx ON one_use_link (expires_at);
