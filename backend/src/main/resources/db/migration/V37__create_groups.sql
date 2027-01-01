-- Groups, which host nets (spec A3.1 §3.1). GROUP is a reserved word in SQL. A deleted Group is only
-- marked, so that the history of its nets can refer to it and an Admin can restore it.
CREATE TABLE ncm_group (
  id uuid PRIMARY KEY,
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 100),
  group_type_id uuid NOT NULL REFERENCES group_type (id),
  -- In any form, because a Group may have a callsign that the FCC doesn't know.
  callsign text NOT NULL CHECK (callsign = btrim(callsign) AND length(callsign) BETWEEN 1 AND 20),
  -- It becomes a link, so nothing but a web address may be here.
  website text CHECK (website ~* '^https?://' AND length(website) <= 500),
  description text CHECK (length(description) <= 2000),
  date_added timestamptz NOT NULL,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0
);

-- A table of its own, so that lists of Groups don't load the pictures. PNG, at most 100 pixels wide
-- and high (spec A3.2 §5), which is never larger than 64 KiB.
CREATE TABLE group_logo (
  group_id uuid PRIMARY KEY REFERENCES ncm_group (id),
  image bytea NOT NULL CHECK (octet_length(image) BETWEEN 1 AND 65536)
);

-- Who may change a Group. A deleted User account keeps its rows here: it has no rights while it is
-- deleted, and has them again if an Admin restores it.
CREATE TABLE group_manager (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  user_id uuid NOT NULL REFERENCES user_account (id),
  -- Empty if an Admin added them. Then admin_action has the Admin.
  added_by_user_id uuid REFERENCES user_account (id),
  date_added timestamptz NOT NULL,
  UNIQUE (group_id, user_id)
);

CREATE INDEX group_manager_user_id_idx ON group_manager (user_id);

-- The frequencies are free text (spec A3.1 §3.1). The order is checked at the end of a transaction,
-- so that two rows can change places.
CREATE TABLE group_frequency (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  band_id uuid NOT NULL REFERENCES band (id),
  frequency text NOT NULL
    CHECK (frequency = btrim(frequency) AND length(frequency) BETWEEN 1 AND 50),
  backup_frequency text
    CHECK (backup_frequency = btrim(backup_frequency) AND length(backup_frequency) BETWEEN 1 AND 50),
  position integer NOT NULL CHECK (position >= 0),
  version bigint NOT NULL DEFAULT 0,
  UNIQUE (group_id, position) DEFERRABLE INITIALLY DEFERRED
);
