-- What a Group saves for its nets (spec A3.1 §3.1). Everything here is only marked deleted.
CREATE TABLE group_preamble (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 100),
  -- HTML with a few kinds of formatting (spec A3.5).
  text text NOT NULL CHECK (length(text) <= 20000),
  added_by_user_id uuid NOT NULL REFERENCES user_account (id),
  date_added timestamptz NOT NULL,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0
);

CREATE INDEX group_preamble_group_id_idx ON group_preamble (group_id);

CREATE TABLE group_closing (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 100),
  -- Like the text of a preamble.
  text text NOT NULL CHECK (length(text) <= 20000),
  added_by_user_id uuid NOT NULL REFERENCES user_account (id),
  date_added timestamptz NOT NULL,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0
);

CREATE INDEX group_closing_group_id_idx ON group_closing (group_id);

CREATE TABLE roll_call (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 100),
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0,
  -- For the link of a net template. Starts with the Group, so it also finds a Group's roll calls.
  UNIQUE (group_id, id)
);

-- Checked at the end of a transaction, so that two callsigns can change places.
CREATE TABLE roll_call_callsign (
  roll_call_id uuid NOT NULL REFERENCES roll_call (id),
  position integer NOT NULL CHECK (position BETWEEN 0 AND 199),
  callsign text NOT NULL
    CHECK (callsign = upper(btrim(callsign)) AND length(callsign) BETWEEN 1 AND 20),
  PRIMARY KEY (roll_call_id, position),
  UNIQUE (roll_call_id, callsign) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE net_template (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 100),
  -- May hold variables such as {date}, which are filled in when a net is created (spec A3.4).
  default_net_name text NOT NULL
    CHECK (default_net_name = btrim(default_net_name) AND length(default_net_name) BETWEEN 1 AND 200),
  net_type_id uuid NOT NULL REFERENCES net_type (id),
  roll_call_id uuid,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0,
  -- Only a roll call of the same Group.
  CONSTRAINT net_template_roll_call_fkey
    FOREIGN KEY (group_id, roll_call_id) REFERENCES roll_call (group_id, id)
);

CREATE INDEX net_template_group_id_idx ON net_template (group_id);

CREATE TABLE net_template_band (
  net_template_id uuid NOT NULL REFERENCES net_template (id),
  position integer NOT NULL CHECK (position >= 0),
  band_id uuid NOT NULL REFERENCES band (id),
  PRIMARY KEY (net_template_id, position),
  UNIQUE (net_template_id, band_id) DEFERRABLE INITIALLY DEFERRED
);

-- The first one is the primary frequency (spec A3.4 AC5).
CREATE TABLE net_template_frequency (
  net_template_id uuid NOT NULL REFERENCES net_template (id),
  position integer NOT NULL CHECK (position >= 0),
  band_id uuid NOT NULL REFERENCES band (id),
  frequency text NOT NULL
    CHECK (frequency = btrim(frequency) AND length(frequency) BETWEEN 1 AND 50),
  backup_frequency text
    CHECK (backup_frequency = btrim(backup_frequency) AND length(backup_frequency) BETWEEN 1 AND 50),
  PRIMARY KEY (net_template_id, position)
);
