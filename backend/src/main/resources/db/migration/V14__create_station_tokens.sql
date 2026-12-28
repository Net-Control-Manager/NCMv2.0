-- Browsers signed in with a callsign and no User account (spec A2.2 §3.4). A token never expires, so
-- only its hash is stored: a leaked database or backup can't be used to sign in. An ended token's
-- row is deleted.
CREATE TABLE station_token (
  -- For Admins, who never see the hash.
  id uuid PRIMARY KEY,
  token_hash text NOT NULL UNIQUE,
  -- Without spaces around it and in capitals. One callsign may be signed in on several devices.
  callsign text NOT NULL,
  created_at timestamptz NOT NULL,
  last_used_at timestamptz NOT NULL
);

CREATE INDEX station_token_callsign_idx ON station_token (callsign);
