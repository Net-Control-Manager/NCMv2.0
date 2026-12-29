-- NCM's own log lines, kept for 90 days for the admin portal (spec A2.7 AC20). Never personal data
-- (AC21): what libraries log is stored without its text.
CREATE TABLE system_log (
  -- Grows in the order in which the lines were written.
  id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  logged_at timestamptz NOT NULL,
  level text NOT NULL,
  source text NOT NULL,
  text text NOT NULL,
  CONSTRAINT system_log_level_check CHECK (level IN ('ERROR', 'WARN', 'INFO'))
);

CREATE INDEX system_log_logged_at_idx ON system_log (logged_at);
