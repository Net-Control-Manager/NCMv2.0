-- Active licenses from the FCC's weekly files (spec A2.3). Every import replaces all rows, so no
-- other table may refer to them. Everything here is public in the FCC's own database.
CREATE TABLE gmrs_license (
  -- The FCC's ID of this license ("unique system identifier"). A new holder of a callsign has a
  -- new one.
  fcc_id bigint PRIMARY KEY,
  callsign text NOT NULL UNIQUE,
  service_code text NOT NULL,
  -- A few old amateur licenses have no dates.
  grant_date date,
  expiry_date date,
  -- A person's name is also here, last name first. A club has only this name.
  entity_name text,
  first_name text,
  middle_initial text,
  last_name text,
  name_suffix text,
  street text,
  city text,
  state text,
  zip text,
  po_box text,
  attention_line text,
  frn text,
  -- True if a row with the holder or the amateur details couldn't be read. Its columns are empty.
  is_damaged boolean NOT NULL
);

CREATE TABLE amateur_license (
  LIKE gmrs_license INCLUDING INDEXES,
  operator_class text,
  trustee_callsign text,
  trustee_name text,
  previous_callsign text
);

-- The licenses as they were before the last import. One version, only for repairs by hand.
CREATE TABLE gmrs_license_backup (LIKE gmrs_license);
CREATE TABLE amateur_license_backup (LIKE amateur_license);

-- The last imported file of each license type, so the same file isn't imported twice.
CREATE TABLE fcc_license_import (
  license_type text PRIMARY KEY CHECK (license_type IN ('AMATEUR', 'GMRS')),
  file_date timestamptz NOT NULL,
  imported_at timestamptz NOT NULL
);

-- Rows of the file being imported, one table per kind of row. Not logged: losing them in a crash
-- does no harm.
CREATE UNLOGGED TABLE license_staging (
  fcc_id bigint PRIMARY KEY,
  callsign text NOT NULL,
  service_code text NOT NULL,
  grant_date date,
  expiry_date date
);

CREATE UNLOGGED TABLE license_holder_staging (
  fcc_id bigint PRIMARY KEY,
  is_damaged boolean NOT NULL,
  entity_name text,
  first_name text,
  middle_initial text,
  last_name text,
  name_suffix text,
  street text,
  city text,
  state text,
  zip text,
  po_box text,
  attention_line text,
  frn text
);

CREATE UNLOGGED TABLE amateur_details_staging (
  fcc_id bigint PRIMARY KEY,
  is_damaged boolean NOT NULL,
  operator_class text,
  trustee_callsign text,
  trustee_name text,
  previous_callsign text
);
