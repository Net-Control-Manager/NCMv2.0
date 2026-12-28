-- Counts login attempts, to pause an account after too many wrong ones (spec A2.1 AC14).
-- attempt_key is a SHA-256 hash of the account and the address, so neither is stored here.
-- After expires_at the row no longer counts, and a nightly job deletes it.
CREATE TABLE login_attempt (
  attempt_key text PRIMARY KEY,
  attempts int NOT NULL,
  expires_at timestamptz NOT NULL
);

CREATE INDEX login_attempt_expires_at_idx ON login_attempt (expires_at);
