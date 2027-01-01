-- When the FCC gives a licensee a new callsign, it is a new license and so a new Station. The old
-- Station points to it, so its history stays with the person (spec A2.6 AC1 to AC4).
ALTER TABLE station
  -- The FCC's number of the licensee. It is the same on all licenses of one person or club.
  ADD COLUMN frn text,
  -- Never empty again once it is set. FCC IDs only go up, so links can't form a loop.
  ADD COLUMN replaced_by_station_id bigint REFERENCES station (id),
  ADD CONSTRAINT station_replaced_by_newer_check CHECK (replaced_by_station_id > id),
  ADD CONSTRAINT station_replaced_is_deactivated_check
    CHECK (replaced_by_station_id IS NULL OR is_deactivated);

-- The next weekly update copies it anyway, but a license that ends before that would be gone.
UPDATE station SET frn = license.frn FROM amateur_license license WHERE license.fcc_id = station.id;
UPDATE station SET frn = license.frn FROM gmrs_license license WHERE license.fcc_id = station.id;
