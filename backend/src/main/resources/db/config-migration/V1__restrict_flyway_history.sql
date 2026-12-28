-- The running app has no business with the migration history (same rule as the ncm database).
REVOKE ALL ON flyway_schema_history FROM ncm_config_app;
