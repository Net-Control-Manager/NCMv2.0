-- Set by a password reset of a User who has an authenticator app (spec A2.2 AC24). Until the next
-- login with the app or a recovery code, codes by email are refused: access to the mailbox would
-- otherwise be enough for both the reset and the second login step.
ALTER TABLE user_account ADD COLUMN must_use_app boolean NOT NULL DEFAULT false;
