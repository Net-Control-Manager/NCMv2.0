-- True once Admins were told by email that this file is old (spec A2.3 AC16). A newer file sets it
-- back.
ALTER TABLE fcc_license_import ADD COLUMN is_age_notice_sent boolean NOT NULL DEFAULT false;

INSERT INTO email_template (template_key, description, subject_template, html_template, text_template)
VALUES
(
  'fcc-license-file-old',
  'To Admins, once per file: the last imported file of FCC licenses is more than three weeks old. Values: licenseType (Amateur or GMRS), fileDate.',
  'The {{licenseType}} licenses are more than three weeks old',
  $html$<p>The FCC normally publishes a new file of {{licenseType}} licenses every week. The last one that Net Control Manager imported is from {{fileDate}}.</p>
<p>NCM keeps using these licenses, so new, changed and ended ones are missing. It looks for a newer file every Monday at 01:00 Central Time.</p>
<p>You get this email only once, until a newer file was imported.</p>$html$,
  $text$The FCC normally publishes a new file of {{licenseType}} licenses every week. The last one that Net Control Manager imported is from {{fileDate}}.

NCM keeps using these licenses, so new, changed and ended ones are missing. It looks for a newer file every Monday at 01:00 Central Time.

You get this email only once, until a newer file was imported.$text$
);
