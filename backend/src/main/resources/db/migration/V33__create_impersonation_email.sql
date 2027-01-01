-- Tells a User that an Admin starts to act as them (spec A2.7 AC9).
INSERT INTO email_template
  (template_key, description, subject_template, html_template, text_template, sample_values,
    required_values)
VALUES (
  'impersonation-notice',
  'Tells a User that an Admin is using NCM as them now. No values.',
  'An Admin is using your Net Control Manager account to help you',
  $html$<p>An NCM Admin is now using Net Control Manager as you, for 30 minutes at most. Admins do this to help Users or to solve a problem.</p>
<p>The Admin can't see or change your password, and can't change your email address or your 2FA, or delete your account. NCM records what the Admin changes.</p>
<p>If you didn't expect this, contact an NCM Admin.</p>$html$,
  $text$An NCM Admin is now using Net Control Manager as you, for 30 minutes at most. Admins do this to help Users or to solve a problem.

The Admin can't see or change your password, and can't change your email address or your 2FA, or delete your account. NCM records what the Admin changes.

If you didn't expect this, contact an NCM Admin.$text$,
  '{}',
  '{}'
);
