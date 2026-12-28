import { useState } from 'react';
import { z } from 'zod';
import type { ExternalServiceKeyStatusResponse } from '../../../api';
import { Form } from '../../../components/Form';
import { Panel } from '../../../components/Panel';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useChangeKey } from '../hooks/useChangeKey';
import { useRecentCode } from '../hooks/useRecentCode';
import { KeyStatus } from './KeyStatus';
import { RecentCodeDialog } from './RecentCodeDialog';

const KEY_TEXTS = {
  SMTP2GO_API_KEY: {
    title: 'SMTP2Go API key',
    description: 'NCM sends its emails with this key.',
  },
  SMTP2GO_SENDER_ADDRESS: {
    title: 'SMTP2Go sender address',
    description: 'The address that emails from NCM come from.',
  },
};

const schema = z.object({ value: z.string().trim().min(1, 'Enter the new value.') });

export function ExternalServiceKeyPanel({ name, updatedAt }: ExternalServiceKeyStatusResponse) {
  const form = useSchemaForm(schema, { value: '' });
  const [isJustSaved, setIsJustSaved] = useState(false);
  const changeKey = useChangeKey(name);
  const { isCodeRequested, answerCodeRequest, runWithRecentCode } = useRecentCode();

  async function save({ value }: z.infer<typeof schema>) {
    setIsJustSaved(false);
    const isSaved = await runWithRecentCode(() => changeKey(value));
    if (isSaved) form.resetField('value');
    setIsJustSaved(isSaved);
    // The dialog and the disabled button both lose the focus.
    form.setFocus('value');
  }

  return (
    <Panel {...KEY_TEXTS[name]}>
      <KeyStatus updatedAt={updatedAt} isJustSaved={isJustSaved} />
      <Form form={form} onSubmit={save} submitLabel="Save">
        <TextField
          name="value"
          label="New value"
          hint="You can't see a saved value again, only replace it."
          isMasked
        />
      </Form>
      {/* Outside the form: React would also send this form when the dialog's form is sent. */}
      <RecentCodeDialog isOpen={isCodeRequested} onAnswer={answerCodeRequest} />
    </Panel>
  );
}
