import { z } from 'zod';
import { type EmailLayoutResponse, previewEmailLayout, updateEmailLayout } from '../../../api';
import { TextAreaField } from '../../../components/TextAreaField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { emailTextRule } from '../emailTextRule';
import { EmailEditor } from './EmailEditor';

const schema = z.object({
  htmlLayout: emailTextRule,
  textLayout: emailTextRule,
  version: z.number(),
});

type LayoutValues = z.infer<typeof schema>;

const PLACEHOLDERS = ['{{subject}}', '{{{body}}}'];

export function LayoutEditor({ layout }: { layout: EmailLayoutResponse }) {
  const form = useSchemaForm(schema, valuesOf(layout));

  return (
    <EmailEditor
      form={form}
      description="Every email appears inside this layout, at the place of {{{body}}}."
      placeholders={PLACEHOLDERS}
      renderDraft={async (body) => (await previewEmailLayout({ body })).data}
      saveDraft={async (body) => valuesOf((await updateEmailLayout({ body })).data)}
    >
      <TextAreaField name="htmlLayout" label="HTML" rows={22} />
      <TextAreaField name="textLayout" label="Plain text" rows={6} />
    </EmailEditor>
  );
}

function valuesOf({ htmlLayout, textLayout, version }: EmailLayoutResponse): LayoutValues {
  return { htmlLayout, textLayout, version };
}
