-- Owners (spec A2.7 AC28): Admins whom nobody else can change, and whom nobody can remove. The app
-- sets this only for the first Admin. Everyone else becomes an owner with a command in the database.
ALTER TABLE admin_account
  ADD COLUMN is_owner boolean NOT NULL DEFAULT false,
  ADD CONSTRAINT admin_account_owner_check CHECK (NOT (is_owner AND is_deleted));

-- The recorded first Admin. Older installs have no such record: there it is the only active Admin.
-- If neither is there, nobody becomes an owner, because a wrong one could not be removed.
WITH recorded AS (
  SELECT subject_id AS id FROM admin_action WHERE kind = 'FIRST_ADMIN_CREATED'
), active AS (
  SELECT admin.id FROM admin_account admin
  WHERE NOT admin.is_deleted AND EXISTS (
    SELECT 1 FROM totp_secret totp
    WHERE totp.account_name = 'admin:' || admin.id AND totp.is_active)
)
UPDATE admin_account SET is_owner = true
WHERE NOT is_deleted AND (
  id IN (SELECT id FROM recorded)
  OR NOT EXISTS (SELECT 1 FROM recorded)
    AND (SELECT count(*) FROM active) = 1 AND id IN (SELECT id FROM active));

-- Stations and email templates have no UUID (spec A2.7 AC3). The rights on the table stay as they
-- are: the app may only add rows.
ALTER TABLE admin_action ALTER COLUMN subject_id TYPE text USING subject_id::text;
