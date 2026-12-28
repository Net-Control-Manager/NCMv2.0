-- Runs as the superuser: when postgres first starts on an empty volume, and on every deployment
-- (the database-setup service).
-- Must stay safe to run again: existing objects are kept, passwords are reset from the environment.
--
-- ncm_config holds External Service Keys (spec A1.3 §3.2). It is a separate database with its own
-- roles, so the main app login (ncm_app) can't reach it, even through a SQL injection bug.

\getenv config_migrator_password NCM_CONFIG_MIGRATOR_PASSWORD
\getenv config_app_password NCM_CONFIG_APP_PASSWORD

-- Roles: ncm_config_migrator runs its Flyway migrations and owns the schema; ncm_config_app is the
-- running application.
SELECT 'CREATE ROLE ncm_config_migrator'
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ncm_config_migrator') \gexec
SELECT 'CREATE ROLE ncm_config_app'
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ncm_config_app') \gexec

ALTER ROLE ncm_config_migrator LOGIN PASSWORD :'config_migrator_password';
ALTER ROLE ncm_config_app LOGIN PASSWORD :'config_app_password';

-- Database: only the two config roles may connect.
SELECT 'CREATE DATABASE ncm_config'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'ncm_config') \gexec

REVOKE ALL ON DATABASE ncm_config FROM PUBLIC;
GRANT CONNECT ON DATABASE ncm_config TO ncm_config_migrator, ncm_config_app;

ALTER ROLE ncm_config_migrator IN DATABASE ncm_config SET search_path = config;
ALTER ROLE ncm_config_app IN DATABASE ncm_config SET search_path = config;

\connect ncm_config

-- Nobody may create objects in public; everything lives in the config schema.
REVOKE ALL ON SCHEMA public FROM PUBLIC;

CREATE SCHEMA IF NOT EXISTS config AUTHORIZATION ncm_config_migrator;
GRANT USAGE ON SCHEMA config TO ncm_config_app;

-- Covers every table and sequence that migrations create later.
ALTER DEFAULT PRIVILEGES FOR ROLE ncm_config_migrator IN SCHEMA config
  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO ncm_config_app;
ALTER DEFAULT PRIVILEGES FOR ROLE ncm_config_migrator IN SCHEMA config
  GRANT USAGE ON SEQUENCES TO ncm_config_app;
