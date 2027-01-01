import { z } from 'zod';
import {
  type EmailTemplateResponse,
  previewEmailTemplate,
  updateEmailTemplate,
} from '../../../api';
import { TextAreaField } from '../../../components/TextAreaField';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { emailTextRule } from '../emailTextRule';
import { EmailEditor } from './EmailEditor';

const schema = z.object({
  subjectTemplate: emailTextRule.max(200, 'Use at most 200 characters.'),
  htmlTemplate: emailTextRule,
  textTemplate: emailTextRule,
  version: z.number(),
});

type TemplateValues = z.infer<typeof schema>;

export function TemplateEditor({ template }: { template: EmailTemplateResponse }) {
  const { templateKey, description, placeholders } = template;
  const path = { templateKey };
  const form = useSchemaForm(schema, valuesOf(template));

  return (
    <EmailEditor
      form={form}
      description={description}
      placeholders={placeholders}
      renderDraft={async (body) => (await previewEmailTemplate({ path, body })).data}
      saveDraft={async (body) => valuesOf((await updateEmailTemplate({ path, body })).data)}
    >
      <TextField name="subjectTemplate" label="Subject" autoComplete="off" />
      <TextAreaField name="htmlTemplate" label="HTML" rows={14} />
      <TextAreaField name="textTemplate" label="Plain text" rows={10} />
    </EmailEditor>
  );
}

function valuesOf(template: EmailTemplateResponse): TemplateValues {
  const { subjectTemplate, htmlTemplate, textTemplate, version } = template;
  return { subjectTemplate, htmlTemplate, textTemplate, version };
}
