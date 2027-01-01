-- Someone who stops managing a Group can't come back with an older invitation (spec A3.3 AC5). The
-- invitation isn't deleted: managers see the list of open invitations, and one that disappeared with
-- a manager would tell them that manager's email address (spec A3.3 §5.3).
ALTER TABLE group_manager_invitation ADD COLUMN is_ended boolean NOT NULL DEFAULT false;

-- Doesn't have the name of the Group, for the same reason as the other emails about Groups: Users
-- choose it freely.
INSERT INTO email_template
  (template_key, description, subject_template, html_template, text_template, sample_values,
    required_values)
VALUES
(
  'group-deleted-notice',
  'Tells a User that another manager deleted a Group that they managed. Values: groupsPage.',
  'A Group that you managed was deleted in Net Control Manager',
  $html$<p>Another manager deleted a Group that you managed in Net Control Manager.</p>
<p><a href="{{groupsPage}}">Open My Groups</a> to see the Groups that you still manage.</p>
<p>Nothing is lost: an NCM Admin can restore the Group. If you didn't expect this, contact an NCM Admin.</p>$html$,
  $text$Another manager deleted a Group that you managed in Net Control Manager.

Open My Groups to see the Groups that you still manage:
{{groupsPage}}

Nothing is lost: an NCM Admin can restore the Group. If you didn't expect this, contact an NCM Admin.$text$,
  '{"groupsPage": "https://ncm.example/groups"}',
  '{groupsPage}'
);
