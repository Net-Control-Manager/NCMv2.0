-- Email addresses that were invited to manage a Group (spec A3.2 AC10, AC11). Nothing here says
-- whether an address has an account. An invitation is deleted when it is accepted or declined, or
-- after it has ended.
CREATE TABLE group_manager_invitation (
  id uuid PRIMARY KEY,
  group_id uuid NOT NULL REFERENCES ncm_group (id),
  -- Written like the address of an account, so that both can be compared.
  email text NOT NULL CHECK (email <> ''),
  -- Empty if an Admin invited them. Then admin_action has the Admin.
  invited_by_user_id uuid REFERENCES user_account (id),
  expires_at timestamptz NOT NULL,
  UNIQUE (group_id, email)
);

CREATE INDEX group_manager_invitation_email_idx ON group_manager_invitation (email);

-- Neither email has the name of the Group. Users choose that name freely, and could otherwise have
-- NCM send any text, such as a false warning with a link, to any address.
INSERT INTO email_template
  (template_key, description, subject_template, html_template, text_template, sample_values,
    required_values)
VALUES
(
  'group-invitation',
  'Invites an email address to manage a Group. Goes out in the same words with and without an account. Values: groupsPage, signUpPage.',
  'You are invited to manage a Group in Net Control Manager',
  $html$<p>Someone invited you to manage a Group in Net Control Manager (NCM). A Group is an organization that hosts radio nets, such as a club.</p>
<p><a href="{{groupsPage}}">Open My Groups</a> to see the invitation, and to accept or decline it. Log in with this email address.</p>
<p>If you don't have an NCM account yet, <a href="{{signUpPage}}">sign up</a> with this email address first.</p>
<p>The invitation ends after 7 days. If you didn't expect it, you can ignore this email.</p>$html$,
  $text$Someone invited you to manage a Group in Net Control Manager (NCM). A Group is an organization that hosts radio nets, such as a club.

Open My Groups to see the invitation, and to accept or decline it. Log in with this email address:
{{groupsPage}}

If you don't have an NCM account yet, sign up with this email address first:
{{signUpPage}}

The invitation ends after 7 days. If you didn't expect it, you can ignore this email.$text$,
  '{"groupsPage": "https://ncm.example/groups", "signUpPage": "https://ncm.example/signup"}',
  '{groupsPage,signUpPage}'
),
(
  'group-manager-notice',
  'Tells a User that they now manage a Group, because a manager added their callsign. Values: groupsPage.',
  'You now manage a Group in Net Control Manager',
  $html$<p>A manager of a Group in Net Control Manager added you by your callsign. You now manage this Group too.</p>
<p><a href="{{groupsPage}}">Open My Groups</a> to see it.</p>
<p>If you didn't expect this, contact an NCM Admin.</p>$html$,
  $text$A manager of a Group in Net Control Manager added you by your callsign. You now manage this Group too.

Open My Groups to see it:
{{groupsPage}}

If you didn't expect this, contact an NCM Admin.$text$,
  '{"groupsPage": "https://ncm.example/groups"}',
  '{groupsPage}'
);
