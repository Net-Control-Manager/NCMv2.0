-- Saved places and areas of a Group, and the Group's own kinds of them (spec A3.1 §3.1). Everything
-- else about them comes with M.A6. Both are only marked deleted.
CREATE TABLE group_poi_type (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  name text NOT NULL CHECK (name = btrim(name) AND length(name) BETWEEN 1 AND 50),
  -- PNG.
  icon bytea NOT NULL CHECK (octet_length(icon) BETWEEN 1 AND 65536),
  added_by_user_id uuid NOT NULL REFERENCES user_account (id),
  date_added timestamptz NOT NULL,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0,
  -- For the link of a POI. Starts with the Group, so it also finds a Group's POI types.
  UNIQUE (group_id, id)
);

CREATE TABLE group_poi (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  group_poi_type_id uuid NOT NULL,
  -- A GeoJSON Feature with a name, as GeoJsonValidator accepts it.
  geo_json jsonb NOT NULL
    CHECK (jsonb_typeof(geo_json) = 'object' AND length(geo_json::text) <= 100000),
  added_by_user_id uuid NOT NULL REFERENCES user_account (id),
  date_added timestamptz NOT NULL,
  is_deleted boolean NOT NULL DEFAULT false,
  version bigint NOT NULL DEFAULT 0,
  -- Only a type of the same Group.
  CONSTRAINT group_poi_type_fkey
    FOREIGN KEY (group_id, group_poi_type_id) REFERENCES group_poi_type (group_id, id)
);

CREATE INDEX group_poi_group_id_idx ON group_poi (group_id);
