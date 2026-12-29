-- Tells Admins that an import of FCC licenses didn't work (spec A2.3 AC15).
INSERT INTO email_template (template_key, description, subject_template, html_template, text_template)
VALUES
(
  'fcc-license-import-failed',
  'To Admins: an import of FCC licenses was refused or failed. Values: licenseType (Amateur or GMRS), reason.',
  'The import of {{licenseType}} licenses failed',
  $html$<p>Net Control Manager couldn't import the FCC's file of {{licenseType}} licenses.</p>
<p>Reason: {{reason}}</p>
<p>Nothing was changed: NCM keeps using the licenses it already had. It tries again every Monday at 01:00 Central Time.</p>$html$,
  $text$Net Control Manager couldn't import the FCC's file of {{licenseType}} licenses.

Reason: {{reason}}

Nothing was changed: NCM keeps using the licenses it already had. It tries again every Monday at 01:00 Central Time.$text$
);
