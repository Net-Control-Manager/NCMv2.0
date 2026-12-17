-- Exists only in tests: proves what ncm_app may do with a table created by a migration.
CREATE TABLE IF NOT EXISTS test_row (
  id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name text NOT NULL
);
