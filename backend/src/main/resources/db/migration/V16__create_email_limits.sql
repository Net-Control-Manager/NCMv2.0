-- When emails were sent to an address, to limit how many it gets in an hour (spec A2.2 AC25).
-- limit_key is a SHA-256 hash of the kind of email and the address, so the address isn't stored.
CREATE TABLE email_limit (
  limit_key text PRIMARY KEY,
  -- Only emails that count. A nightly job deletes rows without any from the last hour.
  sent_at timestamptz[] NOT NULL
);
