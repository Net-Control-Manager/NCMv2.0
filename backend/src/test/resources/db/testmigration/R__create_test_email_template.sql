-- Exists only in tests: a template to render, preview and edit.
INSERT INTO email_template (template_key, description, subject_template, html_template, text_template)
VALUES (
  'test-greeting',
  'Test template',
  'Hello {{callsign}}',
  '<p>Hello <strong>{{callsign}}</strong>, welcome to {{netName}}.</p>',
  'Hello {{callsign}}, welcome to {{netName}}.'
)
ON CONFLICT (template_key) DO NOTHING;
