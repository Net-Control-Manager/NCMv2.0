-- Stations with an FCC license (spec A2.4 §3.1). Unlicensed ones get their own table (A2.5).
CREATE TABLE station (
  -- The FCC's ID of the license. A new holder of a callsign has a new one, and so a new Station.
  id bigint PRIMARY KEY,
  callsign text NOT NULL,
  license_type text NOT NULL CHECK (license_type IN ('AMATEUR', 'GMRS')),
  -- A club has only a first name: its whole name.
  first_name text,
  last_name text,
  -- Longitude first. Empty if the address couldn't be found.
  lat_long geography(Point, 4326),
  city text,
  county text,
  district text,
  state text,
  zip text,
  country text NOT NULL,
  grid_square text,
  what3words text,
  email text,
  phone_number text,
  credentials text,
  date_created timestamptz NOT NULL,
  is_deactivated boolean NOT NULL DEFAULT false,
  -- SHA-256 of the license's name and address, and of its address only, as last copied. They show
  -- which licenses changed, without mistaking the User's own changes for one.
  license_hash text NOT NULL,
  address_hash text NOT NULL,
  version bigint NOT NULL,
  -- For the links below.
  UNIQUE (id, license_type)
);

-- Earlier holders of a callsign keep it, deactivated.
CREATE UNIQUE INDEX station_active_callsign_idx ON station (callsign) WHERE NOT is_deactivated;

-- A User's own Stations (spec A2.4 AC6). The constant types let the foreign keys check the type, so
-- one Station can't be one User's ham Station and another's GMRS Station.
ALTER TABLE user_account
  ADD COLUMN ham_station_id bigint UNIQUE,
  ADD COLUMN gmrs_station_id bigint UNIQUE,
  ADD COLUMN ham_license_type text NOT NULL GENERATED ALWAYS AS ('AMATEUR') STORED,
  ADD COLUMN gmrs_license_type text NOT NULL GENERATED ALWAYS AS ('GMRS') STORED,
  ADD CONSTRAINT user_account_ham_station_fkey
    FOREIGN KEY (ham_station_id, ham_license_type) REFERENCES station (id, license_type),
  ADD CONSTRAINT user_account_gmrs_station_fkey
    FOREIGN KEY (gmrs_station_id, gmrs_license_type) REFERENCES station (id, license_type);
