-- What Admins changed, and which Admin did it (spec A2.2 AC26). Holds only IDs and the kind of
-- action, never personal data or secrets. Append-only: the app may only add rows.
-- Changes to External Service Keys are in external_service_key_change in the ncm_config database.
CREATE TABLE admin_action (
  id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  kind text NOT NULL,
  admin_id uuid,
  -- The Admin, User or station token that was changed: the kind says which. No foreign key, because
  -- a revoked token's row is gone.
  subject_id uuid NOT NULL,
  happened_at timestamptz NOT NULL,
  -- NCM itself creates the first Admin, from the settings. Everything else has an Admin behind it.
  CONSTRAINT admin_action_admin_id_check CHECK (
    (admin_id IS NULL) = (kind = 'FIRST_ADMIN_CREATED'))
);

REVOKE UPDATE, DELETE ON admin_action FROM ncm_app;
