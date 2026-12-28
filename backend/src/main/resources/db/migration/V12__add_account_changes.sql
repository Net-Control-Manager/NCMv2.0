-- Night mode (spec A2.2 AC18). Empty until the User chooses, so logging in doesn't change what this
-- browser already shows.
ALTER TABLE user_account ADD COLUMN is_dark_mode boolean;

-- Instead of the confirmation link, so that the answer to the request can stay the same.
INSERT INTO email_template (template_key, description, subject_template, html_template, text_template)
VALUES
(
  'email-change-address-in-use',
  'Email change to an address that already has an account, sent to that address. No values.',
  'This address already has a Net Control Manager account',
  $html$<p>Someone, perhaps you, asked to use this email address for another Net Control Manager account.</p>
<p>That isn't possible, because this address already has an account. If that account was deleted, an NCM Admin can restore it.</p>
<p>Nothing has changed. If it wasn't you, you can ignore this email.</p>$html$,
  $text$Someone, perhaps you, asked to use this email address for another Net Control Manager account.

That isn't possible, because this address already has an account. If that account was deleted, an NCM Admin can restore it.

Nothing has changed. If it wasn't you, you can ignore this email.$text$
);
