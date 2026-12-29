-- Names that a User chose instead of the ones on the FCC license (spec A2.6 AC7). They are kept
-- beside them, so the weekly update can go on copying the license.
ALTER TABLE station
  ADD COLUMN changed_first_name text,
  ADD COLUMN changed_last_name text;
