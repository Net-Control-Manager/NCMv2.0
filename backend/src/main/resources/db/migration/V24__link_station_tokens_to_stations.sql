-- Stations without an FCC license (spec A2.5 §3.4). They end after 7 days or when their sign-in
-- does. They are only marked deleted, so that the history of nets can refer to them.
CREATE TABLE temporary_station (
  id uuid PRIMARY KEY,
  -- In capitals. Never has the form of an FCC callsign.
  callsign text NOT NULL,
  created_at timestamptz NOT NULL,
  is_deleted boolean NOT NULL DEFAULT false
);

CREATE UNIQUE INDEX temporary_station_active_callsign_idx ON temporary_station (callsign)
  WHERE NOT is_deleted;

-- A token now belongs to exactly one Station of either kind, not to a callsign that may get a new
-- holder. Nobody has a token yet: no endpoint has ever issued one.
DELETE FROM station_token;

ALTER TABLE station_token
  DROP COLUMN callsign,
  ADD COLUMN station_id bigint REFERENCES station (id),
  ADD COLUMN temporary_station_id uuid UNIQUE REFERENCES temporary_station (id),
  ADD CONSTRAINT station_token_one_station_check
    CHECK (num_nonnulls(station_id, temporary_station_id) = 1);

CREATE INDEX station_token_station_id_idx ON station_token (station_id);
