-- Group Types, Net Types and Bands (spec A3.1 §3.1). Default entries belong to nobody and have a
-- place in the list. A custom one belongs to the User who typed it. A removed entry is only marked
-- deleted, because Groups and nets may still use it. Its name can then be used again.
CREATE TABLE group_type (
  id uuid PRIMARY KEY,
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 50),
  is_default boolean NOT NULL,
  owner_id uuid REFERENCES user_account (id),
  position integer UNIQUE DEFERRABLE INITIALLY DEFERRED,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0,
  CONSTRAINT group_type_default_check CHECK (
    is_default = (owner_id IS NULL) AND is_default = (position IS NOT NULL))
);

CREATE TABLE net_type (
  id uuid PRIMARY KEY,
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 50),
  is_default boolean NOT NULL,
  owner_id uuid REFERENCES user_account (id),
  position integer UNIQUE DEFERRABLE INITIALLY DEFERRED,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0,
  CONSTRAINT net_type_default_check CHECK (
    is_default = (owner_id IS NULL) AND is_default = (position IS NOT NULL))
);

CREATE TABLE band (
  id uuid PRIMARY KEY,
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 50),
  is_default boolean NOT NULL,
  owner_id uuid REFERENCES user_account (id),
  position integer UNIQUE DEFERRABLE INITIALLY DEFERRED,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0,
  CONSTRAINT band_default_check CHECK (
    is_default = (owner_id IS NULL) AND is_default = (position IS NOT NULL))
);

-- The default entries count as one owner here.
CREATE UNIQUE INDEX group_type_active_name_idx ON group_type (owner_id, lower(name))
  NULLS NOT DISTINCT WHERE NOT is_deleted;
CREATE UNIQUE INDEX net_type_active_name_idx ON net_type (owner_id, lower(name))
  NULLS NOT DISTINCT WHERE NOT is_deleted;
CREATE UNIQUE INDEX band_active_name_idx ON band (owner_id, lower(name))
  NULLS NOT DISTINCT WHERE NOT is_deleted;

INSERT INTO group_type (id, name, is_default, position)
SELECT gen_random_uuid(), name, true, position
FROM unnest(ARRAY[
  'ARES/RACES', 'Club', 'Social', 'Event', 'Scouts', 'MARS', 'Facility', 'Other'
]) WITH ORDINALITY AS entry (name, position);

INSERT INTO net_type (id, name, is_default, position)
SELECT gen_random_uuid(), name, true, position
FROM unnest(ARRAY[
  'Check In', 'Emergency', 'Event', 'Meeting', 'Training', 'Weather', 'Weekly'
]) WITH ORDINALITY AS entry (name, position);

INSERT INTO band (id, name, is_default, position)
SELECT gen_random_uuid(), name, true, position
FROM unnest(ARRAY[
  'FRS', 'GMRS', 'Rptr 1', 'Rptr 2', 'PS', '160m', '80m', '60m', '40m', '30m', '20m', '17m', '15m',
  '12m', '10m', '6m', '2m', '1.25m', '70cm', '33cm', '23cm', 'OOB'
]) WITH ORDINALITY AS entry (name, position);
