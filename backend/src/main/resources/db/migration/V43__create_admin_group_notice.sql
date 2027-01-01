-- The notice of V40 says that a manager added the User, which isn't true if an Admin did (spec A3.7
-- AC2). Like the other emails about Groups, it doesn't have the name of the Group.
INSERT INTO email_template
  (template_key, description, subject_template, html_template, text_template, sample_values,
    required_values)
VALUES
(
  'group-manager-notice-by-admin',
  'Tells a User that they now manage a Group, because an Admin added their callsign. Values: groupsPage.',
  'You now manage a Group in Net Control Manager',
  $html$<p>An NCM Admin added you by your callsign to the managers of a Group in Net Control Manager. You now manage this Group.</p>
<p><a href="{{groupsPage}}">Open My Groups</a> to see it.</p>
<p>If you didn't expect this, contact an NCM Admin.</p>$html$,
  $text$An NCM Admin added you by your callsign to the managers of a Group in Net Control Manager. You now manage this Group.

Open My Groups to see it:
{{groupsPage}}

If you didn't expect this, contact an NCM Admin.$text$,
  '{"groupsPage": "https://ncm.example/groups"}',
  '{groupsPage}'
);
