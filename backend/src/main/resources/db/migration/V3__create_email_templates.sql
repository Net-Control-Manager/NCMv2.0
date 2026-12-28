-- Email templates, editable by Admins in the admin portal (spec A1.3 §3.3, deliverable 1).
-- Bodies are Mustache. Features add their own templates in their own migrations.
CREATE TABLE email_template (
  id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  template_key text NOT NULL UNIQUE,
  description text NOT NULL,
  subject_template text NOT NULL,
  html_template text NOT NULL,
  text_template text NOT NULL,
  version bigint NOT NULL DEFAULT 0,
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- The one layout every email is wrapped in. {{{body}}} is the rendered template.
CREATE TABLE email_layout (
  id smallint PRIMARY KEY CHECK (id = 1),
  html_layout text NOT NULL,
  text_layout text NOT NULL,
  version bigint NOT NULL DEFAULT 0,
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- Accessible, widely compatible HTML email: a lang attribute, presentation-only tables,
-- a 600px column, inline styles, system fonts, sufficient contrast and a plain-text part.
INSERT INTO email_layout (id, html_layout, text_layout) VALUES (
  1,
  $layout$<!DOCTYPE html>
<html lang="en" xmlns="http://www.w3.org/1999/xhtml">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="x-apple-disable-message-reformatting">
<meta name="color-scheme" content="light">
<meta name="supported-color-schemes" content="light">
<title>{{subject}}</title>
</head>
<body style="margin:0;padding:0;background-color:#f4f4f5;">
<div role="article" aria-roledescription="email" aria-label="{{subject}}" lang="en" style="background-color:#f4f4f5;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="border-collapse:collapse;">
<tr>
<td align="center" style="padding:24px 12px;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="max-width:600px;border-collapse:collapse;">
<tr>
<td style="padding:24px;background-color:#ffffff;color:#18181b;font-family:Arial,Helvetica,sans-serif;font-size:16px;line-height:1.5;">
{{{body}}}
</td>
</tr>
<tr>
<td style="padding:16px 24px;color:#3f3f46;font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:1.5;">
Net Control Manager
</td>
</tr>
</table>
</td>
</tr>
</table>
</div>
</body>
</html>
$layout$,
  $layout${{{body}}}

--
Net Control Manager
$layout$
);
