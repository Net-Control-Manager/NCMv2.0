-- Active licenses that were left out of the last imported file, because their callsign, service code
-- or date can't be read (spec A2.3 AC7). A Station that has one still has a license, so it isn't
-- deactivated (spec A2.4 AC19). Every import replaces the rows of its license type.
CREATE TABLE unreadable_license (
  license_type text NOT NULL CHECK (license_type IN ('AMATEUR', 'GMRS')),
  fcc_id bigint NOT NULL,
  -- Empty if the callsign is what can't be read.
  callsign text,
  PRIMARY KEY (license_type, fcc_id)
);

-- Like the other staging tables (V18), but without a primary key: a damaged file may have such a
-- row twice.
CREATE UNLOGGED TABLE unreadable_license_staging (
  fcc_id bigint NOT NULL,
  callsign text
);
