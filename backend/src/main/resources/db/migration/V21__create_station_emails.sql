-- True until Admins were told by email that this new Station has no location (spec A2.4 AC23).
ALTER TABLE station ADD COLUMN is_location_notice_due boolean NOT NULL DEFAULT false;

INSERT INTO email_template (template_key, description, subject_template, html_template, text_template)
VALUES
(
  'station-updates-failed',
  'To Admins, after a weekly update with failures. Values: count, stations (each with callsign and reason), isShortened.',
  'Stations that could not be updated: {{count}}',
  $html$<p>Net Control Manager compares its Stations with the FCC's licenses every week. {{count}} of them couldn't be updated or still have no location:</p>
<ul>
{{#stations}}
<li>{{callsign}}: {{reason}}</li>
{{/stations}}
</ul>
{{#isShortened}}
<p>The list is too long for one email, so it isn't complete.</p>
{{/isShortened}}
<p>These Stations keep the details they had. NCM tries again every week, and lists them here until it works.</p>$html$,
  $text$Net Control Manager compares its Stations with the FCC's licenses every week. {{count}} of them couldn't be updated or still have no location:

{{#stations}}
- {{callsign}}: {{reason}}
{{/stations}}

{{#isShortened}}
The list is too long for one email, so it isn't complete.

{{/isShortened}}
These Stations keep the details they had. NCM tries again every week, and lists them here until it works.$text$
),
(
  'station-locations-missing',
  'To Admins, at most once a day: new Stations whose address could not be found. Values: count, stations (each with callsign), isShortened.',
  'New Stations without a location: {{count}}',
  $html$<p>Net Control Manager couldn't find the address of {{count}} new Stations:</p>
<ul>
{{#stations}}
<li>{{callsign}}</li>
{{/stations}}
</ul>
{{#isShortened}}
<p>The list is too long for one email. The rest follows in the next one.</p>
{{/isShortened}}
<p>They can use NCM, but have no location. NCM tries again every week.</p>$html$,
  $text$Net Control Manager couldn't find the address of {{count}} new Stations:

{{#stations}}
- {{callsign}}
{{/stations}}

{{#isShortened}}
The list is too long for one email. The rest follows in the next one.

{{/isShortened}}
They can use NCM, but have no location. NCM tries again every week.$text$
);
