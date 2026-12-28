-- Every email the app sends, with everything about it, for Admins to review and search
-- (spec A1.3 deliverable 2). Syslogs carry only the id. Attachment bytes are never stored.
CREATE TABLE email_log (
  id uuid PRIMARY KEY,
  created_at timestamptz NOT NULL,
  status text NOT NULL CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
  status_changed_at timestamptz NOT NULL,
  sender text NOT NULL,
  to_addresses text[] NOT NULL,
  cc_addresses text[] NOT NULL,
  bcc_addresses text[] NOT NULL,
  reply_to text,
  subject text NOT NULL,
  html_body text,
  text_body text,
  template_key text,
  provider_email_id text,
  failure_reason text,
  bulk_batch_id uuid
);

CREATE INDEX email_log_created_at_idx ON email_log (created_at DESC);
CREATE INDEX email_log_bulk_batch_id_idx ON email_log (bulk_batch_id) WHERE bulk_batch_id IS NOT NULL;

CREATE TABLE email_log_attachment (
  email_log_id uuid NOT NULL REFERENCES email_log (id),
  file_name text NOT NULL,
  content_type text NOT NULL,
  size_bytes bigint NOT NULL
);

CREATE INDEX email_log_attachment_email_log_id_idx ON email_log_attachment (email_log_id);
