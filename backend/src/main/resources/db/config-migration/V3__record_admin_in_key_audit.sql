-- Which Admin changed a key (spec A2.1 AC18). It is the ID of an admin_account in the ncm database,
-- so there can be no foreign key.
ALTER TABLE external_service_key_change ADD COLUMN admin_id uuid;

-- Rows from before Admins existed have none. NOT VALID accepts those, but no new row without one.
ALTER TABLE external_service_key_change
  ADD CONSTRAINT external_service_key_change_admin_id_not_null NOT NULL admin_id NOT VALID;
