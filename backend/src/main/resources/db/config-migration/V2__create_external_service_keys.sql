-- External Service Keys (spec A1.3 §3.2). Values are AES-256-GCM encrypted by the app; the
-- encryption key is never stored in a database.
CREATE TABLE external_service_key (
  key_name text PRIMARY KEY,
  nonce bytea NOT NULL,
  ciphertext bytea NOT NULL,
  updated_at timestamptz NOT NULL
);

-- Audit of every key change. Never holds the value. Append-only: the app may only add rows.
CREATE TABLE external_service_key_change (
  id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  key_name text NOT NULL,
  changed_at timestamptz NOT NULL
);

REVOKE UPDATE, DELETE ON external_service_key_change FROM ncm_config_app;
