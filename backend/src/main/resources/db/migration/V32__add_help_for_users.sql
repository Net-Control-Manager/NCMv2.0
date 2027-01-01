-- What Admins do for Users in the admin portal (spec A2.7 AC5 to AC8).

-- What the kind and the subject of an action don't say, for example which Station was released.
-- Only IDs and fixed texts, never personal data or secrets.
ALTER TABLE admin_action ADD COLUMN detail text;

INSERT INTO email_template
  (template_key, description, subject_template, html_template, text_template, sample_values,
    required_values)
VALUES
(
  'authenticator-app-removed-notice',
  'Tells a User that an Admin removed their authenticator app. Values: loginPage.',
  'The authenticator app of your Net Control Manager account was removed',
  $html$<p>An NCM Admin removed the authenticator app and the recovery codes of your Net Control Manager account. You are logged out everywhere.</p>
<p><a href="{{loginPage}}">Log in</a> and set up an authenticator app again on your account page. Until then, your account is less protected.</p>
<p>If you didn't ask for this, change your password now and contact an NCM Admin.</p>$html$,
  $text$An NCM Admin removed the authenticator app and the recovery codes of your Net Control Manager account. You are logged out everywhere.

Log in and set up an authenticator app again on your account page. Until then, your account is less protected:
{{loginPage}}

If you didn't ask for this, change your password now and contact an NCM Admin.$text$,
  '{"loginPage": "https://ncm.example/login"}',
  '{}'
),
(
  'station-released-notice',
  'Tells a User that an Admin released their Station. Values: callsign.',
  'Your Station {{callsign}} was released',
  $html$<p>An NCM Admin released the Station {{callsign}} from your Net Control Manager account. The details that you added to it were deleted.</p>
<p>If the callsign is yours, you can claim it again on your account page. If you have questions, contact an NCM Admin.</p>$html$,
  $text$An NCM Admin released the Station {{callsign}} from your Net Control Manager account. The details that you added to it were deleted.

If the callsign is yours, you can claim it again on your account page. If you have questions, contact an NCM Admin.$text$,
  '{"callsign": "N0CALL"}',
  '{}'
);
