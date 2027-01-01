-- What went wrong and may need an Admin (spec A2.7 AC22). Never personal data (AC21): a Station is
-- named by its callsign, an email by its template.
CREATE TABLE system_error (
  id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  kind text NOT NULL,
  -- What it happened to. The same kind and subject again is counted, not added.
  subject text NOT NULL,
  -- About the last time.
  detail text NOT NULL,
  occurrences integer NOT NULL DEFAULT 1,
  first_at timestamptz NOT NULL,
  last_at timestamptz NOT NULL,
  solved_at timestamptz,
  CONSTRAINT system_error_kind_subject_key UNIQUE (kind, subject)
);
