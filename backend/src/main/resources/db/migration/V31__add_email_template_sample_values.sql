-- What the admin portal's email editor needs to know about each template (spec A2.7 AC25, AC26).
-- sample_values: every value that NCM passes to the template, with a made-up example. They fill
-- the preview, and a template may use no other value. They hold no real person's data.
-- required_values: without these the email is useless, so an edit can't remove them.
-- Neither has a default, so a new template can't forget them.
ALTER TABLE email_template
  ADD COLUMN sample_values jsonb,
  ADD COLUMN required_values text[];

UPDATE email_template SET sample_values = '{}', required_values = '{}';

UPDATE email_template
SET sample_values = '{"link": "https://ncm.example/sample-link"}', required_values = '{link}'
WHERE template_key IN ('sign-up-confirmation', 'email-change-confirmation', 'admin-invitation');

UPDATE email_template
SET sample_values = '{"accountKind": "User", "link": "https://ncm.example/sample-link"}',
  required_values = '{link}'
WHERE template_key = 'password-reset';

UPDATE email_template
SET sample_values = '{"code": "123456"}', required_values = '{code}'
WHERE template_key = 'two-factor-code';

UPDATE email_template
SET sample_values = '{"loginPage": "https://ncm.example/login"}'
WHERE template_key IN ('sign-up-account-exists', 'email-change-notice');

UPDATE email_template
SET sample_values = '{"resetPage": "https://ncm.example/admin/password-reset"}'
WHERE template_key = 'admin-email-change-notice';

UPDATE email_template
SET sample_values = '{"licenseType": "amateur", "reason": "The file could not be downloaded."}'
WHERE template_key = 'fcc-license-import-failed';

UPDATE email_template
SET sample_values = '{"licenseType": "amateur", "fileDate": "January 1, 2026"}'
WHERE template_key = 'fcc-license-file-old';

-- The FCC can't issue these callsigns.
UPDATE email_template
SET sample_values = '{
  "count": 2,
  "stations": [
    {"callsign": "N0CALL", "reason": "The address was not found."},
    {"callsign": "N1CALL", "reason": "The license has expired."}
  ],
  "isShortened": true
}'
WHERE template_key = 'station-updates-failed';

UPDATE email_template
SET sample_values = '{
  "count": 2,
  "stations": [{"callsign": "N0CALL"}, {"callsign": "N1CALL"}],
  "isShortened": true
}'
WHERE template_key = 'station-locations-missing';

ALTER TABLE email_template
  ALTER COLUMN sample_values SET NOT NULL,
  ALTER COLUMN required_values SET NOT NULL;
