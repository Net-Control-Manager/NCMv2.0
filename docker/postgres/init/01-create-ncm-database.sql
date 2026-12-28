-- Runs as the superuser: when postgres first starts on an empty volume, and on every deployment
-- (the database-setup service).
-- Must stay safe to run again: existing objects are kept, passwords are reset from the environment.

\getenv migrator_password NCM_MIGRATOR_PASSWORD
\getenv app_password NCM_APP_PASSWORD

-- Roles: ncm_migrator runs Flyway and owns the schema; ncm_app is the running application.
SELECT 'CREATE ROLE ncm_migrator'
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ncm_migrator') \gexec
SELECT 'CREATE ROLE ncm_app'
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ncm_app') \gexec

ALTER ROLE ncm_migrator LOGIN PASSWORD :'migrator_password';
ALTER ROLE ncm_app LOGIN PASSWORD :'app_password';

-- Database: only the two NCM roles may connect.
SELECT 'CREATE DATABASE ncm'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'ncm') \gexec

REVOKE ALL ON DATABASE ncm FROM PUBLIC;
GRANT CONNECT ON DATABASE ncm TO ncm_migrator, ncm_app;

-- public stays on the search path because the PostGIS types live there.
ALTER ROLE ncm_migrator IN DATABASE ncm SET search_path = ncm, public;
ALTER ROLE ncm_app IN DATABASE ncm SET search_path = ncm, public;

\connect ncm

-- Extensions need superuser rights, so PostGIS is created here and not by Flyway.
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE SCHEMA IF NOT EXISTS ncm AUTHORIZATION ncm_migrator;
GRANT USAGE ON SCHEMA ncm TO ncm_app;

-- Covers every table and sequence that migrations create later.
ALTER DEFAULT PRIVILEGES FOR ROLE ncm_migrator IN SCHEMA ncm
  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO ncm_app;
ALTER DEFAULT PRIVILEGES FOR ROLE ncm_migrator IN SCHEMA ncm
  GRANT USAGE ON SEQUENCES TO ncm_app;
