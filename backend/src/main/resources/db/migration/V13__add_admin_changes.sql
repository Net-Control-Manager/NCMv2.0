-- Adding, changing and removing Admins (spec A2.2 AC6).
ALTER TABLE admin_account
  -- A removed Admin keeps the row, because audit rows name them (ARCHITECTURE §6).
  ADD COLUMN is_deleted boolean NOT NULL DEFAULT false,
  -- False while the password is the one from the settings file, which the setup must replace.
  ADD COLUMN is_password_chosen boolean NOT NULL DEFAULT false,
  -- Empty until an invited Admin opens the link.
  ALTER COLUMN password_hash DROP NOT NULL,
  DROP CONSTRAINT admin_account_email_key;

UPDATE admin_account SET is_password_chosen = true
WHERE EXISTS (
  SELECT 1 FROM totp_secret WHERE account_name = 'admin:' || admin_account.id AND is_active
);

-- A removed Admin's address can be invited again, as a new account.
CREATE UNIQUE INDEX admin_account_email_idx ON admin_account (email) WHERE NOT is_deleted;

-- An Admin's email change has its own purpose, because its link opens another page.
ALTER TABLE one_use_link
  DROP CONSTRAINT one_use_link_purpose_check,
  DROP CONSTRAINT one_use_link_check,
  ADD CONSTRAINT one_use_link_purpose_check CHECK (purpose IN (
    'SIGN_UP', 'PASSWORD_RESET', 'EMAIL_CHANGE', 'ADMIN_INVITATION', 'ADMIN_EMAIL_CHANGE')),
  ADD CONSTRAINT one_use_link_new_email_check CHECK (
    (purpose IN ('EMAIL_CHANGE', 'ADMIN_EMAIL_CHANGE')) = (new_email IS NOT NULL));

INSERT INTO email_template (template_key, description, subject_template, html_template, text_template)
VALUES
(
  'admin-email-change-notice',
  'Email change of an Admin: tells the old address about the request. Values: resetPage.',
  'A new email address was requested for your Net Control Manager Admin account',
  $html$<p>An NCM Admin, perhaps you, asked to change the email address of your Net Control Manager Admin account. The change happens when you open the link sent to the new address and confirm it.</p>
<p>If this is wrong, <a href="{{resetPage}}">choose a new password</a> now. That cancels the request. Then tell the other Admins.</p>$html$,
  $text$An NCM Admin, perhaps you, asked to change the email address of your Net Control Manager Admin account. The change happens when you open the link sent to the new address and confirm it.

If this is wrong, choose a new password now. That cancels the request. Then tell the other Admins:
{{resetPage}}$text$
);
