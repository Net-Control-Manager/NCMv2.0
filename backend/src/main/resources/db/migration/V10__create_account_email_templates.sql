-- The emails about accounts (spec A2.2 §3.2, §3.3). Mustache, wrapped in the shared layout.
INSERT INTO email_template (template_key, description, subject_template, html_template, text_template)
VALUES
(
  'sign-up-confirmation',
  'Sign-up: the link to choose a password. Values: link.',
  'Finish signing up for Net Control Manager',
  $html$<p>Thank you for signing up for Net Control Manager.</p>
<p><a href="{{link}}">Choose your password</a> to finish.</p>
<p>If that doesn't work, copy this address into your browser:<br>{{link}}</p>
<p>The link works once, for 24 hours. If you didn't sign up, you can ignore this email.</p>$html$,
  $text$Thank you for signing up for Net Control Manager.

Open this link to choose your password and finish:
{{link}}

The link works once, for 24 hours. If you didn't sign up, you can ignore this email.$text$
),
(
  'sign-up-account-exists',
  'Sign-up with the address of an existing account. Values: loginPage.',
  'You already have a Net Control Manager account',
  $html$<p>Someone, perhaps you, tried to sign up for Net Control Manager with this email address.</p>
<p>You already have an account. <a href="{{loginPage}}">Log in</a>, or choose a new password there if you forgot yours.</p>
<p>If it wasn't you, you can ignore this email. Nothing has changed.</p>$html$,
  $text$Someone, perhaps you, tried to sign up for Net Control Manager with this email address.

You already have an account. Log in, or choose a new password there if you forgot yours:
{{loginPage}}

If it wasn't you, you can ignore this email. Nothing has changed.$text$
),
(
  'sign-up-account-deleted',
  'Sign-up with the address of a deleted account. No values.',
  'Your Net Control Manager account was deleted',
  $html$<p>Someone, perhaps you, tried to sign up for Net Control Manager with this email address.</p>
<p>The account with this address was deleted, so the address can't be used for a new one. An NCM Admin can restore the account.</p>
<p>If it wasn't you, you can ignore this email. Nothing has changed.</p>$html$,
  $text$Someone, perhaps you, tried to sign up for Net Control Manager with this email address.

The account with this address was deleted, so the address can't be used for a new one. An NCM Admin can restore the account.

If it wasn't you, you can ignore this email. Nothing has changed.$text$
),
(
  'password-reset',
  'The link to choose a new password. Values: accountKind (User or Admin), link.',
  'Reset your Net Control Manager password',
  $html$<p>Someone, perhaps you, asked to reset the password of your NCM {{accountKind}} account.</p>
<p><a href="{{link}}">Choose a new password</a></p>
<p>If that doesn't work, copy this address into your browser:<br>{{link}}</p>
<p>The link works once, for 15 minutes. A newer link cancels this one. If it wasn't you, you can ignore this email. Your password stays the same.</p>$html$,
  $text$Someone, perhaps you, asked to reset the password of your NCM {{accountKind}} account.

Open this link to choose a new password:
{{link}}

The link works once, for 15 minutes. A newer link cancels this one. If it wasn't you, you can ignore this email. Your password stays the same.$text$
),
(
  'two-factor-code',
  'The 2FA code. Values: code.',
  'Your Net Control Manager code',
  $html$<p>Your code is:</p>
<p style="font-size:28px;font-weight:bold;letter-spacing:4px;">{{code}}</p>
<p>It works once, for 10 minutes. A newer code cancels this one.</p>
<p>Never give this code to anyone. If you didn't ask for it, someone may know your password: log in and change it.</p>$html$,
  $text$Your code is: {{code}}

It works once, for 10 minutes. A newer code cancels this one.

Never give this code to anyone. If you didn't ask for it, someone may know your password: log in and change it.$text$
),
(
  'email-change-confirmation',
  'Email change: the link that confirms the new address, sent to that address. Values: link.',
  'Confirm your new email address for Net Control Manager',
  $html$<p>Someone, perhaps you, asked to use this email address for a Net Control Manager account.</p>
<p><a href="{{link}}">Confirm this address</a></p>
<p>If that doesn't work, copy this address into your browser:<br>{{link}}</p>
<p>The link works once, for 24 hours. If it wasn't you, don't open it, and ignore this email.</p>$html$,
  $text$Someone, perhaps you, asked to use this email address for a Net Control Manager account.

Open this link to confirm the address:
{{link}}

The link works once, for 24 hours. If it wasn't you, don't open it, and ignore this email.$text$
),
(
  'email-change-notice',
  'Email change: tells the old address about the request. Values: loginPage.',
  'A new email address was requested for your Net Control Manager account',
  $html$<p>Someone, perhaps you, asked to change the email address of your Net Control Manager account. The change happens when the new address is confirmed.</p>
<p>If it wasn't you, <a href="{{loginPage}}">log in</a> and change your password now. That cancels the request.</p>$html$,
  $text$Someone, perhaps you, asked to change the email address of your Net Control Manager account. The change happens when the new address is confirmed.

If it wasn't you, log in and change your password now. That cancels the request:
{{loginPage}}$text$
),
(
  'account-deleted-notice',
  'Tells a User that their account was deleted. No values.',
  'Your Net Control Manager account was deleted',
  $html$<p>Your Net Control Manager account was deleted, and you are logged out everywhere.</p>
<p>Its data is kept, and this email address can't be used for a new account. An NCM Admin can restore the account.</p>
<p>If you didn't delete it, contact an NCM Admin.</p>$html$,
  $text$Your Net Control Manager account was deleted, and you are logged out everywhere.

Its data is kept, and this email address can't be used for a new account. An NCM Admin can restore the account.

If you didn't delete it, contact an NCM Admin.$text$
),
(
  'admin-invitation',
  'The link for a new Admin to set up their account. Values: link.',
  'You are invited as a Net Control Manager Admin',
  $html$<p>An NCM Admin invited you to become an Admin of Net Control Manager.</p>
<p><a href="{{link}}">Set up your Admin account</a>. You need an authenticator app on your phone.</p>
<p>If that doesn't work, copy this address into your browser:<br>{{link}}</p>
<p>The link works once, for 24 hours. If you didn't expect this, you can ignore this email.</p>$html$,
  $text$An NCM Admin invited you to become an Admin of Net Control Manager.

Open this link to set up your Admin account. You need an authenticator app on your phone:
{{link}}

The link works once, for 24 hours. If you didn't expect this, you can ignore this email.$text$
);
