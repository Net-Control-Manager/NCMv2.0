-- Whether an Admin typed the location. Then the weekly update keeps it until the address on the
-- license changes (spec A2.7 AC16).
ALTER TABLE station ADD COLUMN is_location_typed boolean NOT NULL DEFAULT false;
