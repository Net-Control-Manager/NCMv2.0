import { type ReactNode, useState } from 'react';
import { z } from 'zod';
import { useSchemaForm } from '../hooks/useSchemaForm';
import type { useSensitiveAction } from '../hooks/useSensitiveAction';
import { emailRule } from '../lib/formRules';
import { Form } from './Form';
import { Panel } from './Panel';
import { RecentLoginDialog } from './RecentLoginDialog';
import { StatusMessage } from './StatusMessage';
import { TextField } from './TextField';

const schema = z.object({ newEmail: emailRule });

export type NewEmail = z.infer<typeof schema>;

interface ChangeEmailPanelProps {
  /** The address that counts now. */
  email: string;
  requestChange: ReturnType<typeof useSensitiveAction<NewEmail>>;
  /** What happens now, after the link was sent. */
  describeNextStep: (newEmail: string) => ReactNode;
}

/** On someone's own account page. The new address counts only after its link is opened. */
export function ChangeEmailPanel({
  email,
  requestChange: { mutateAsync, recentLoginDialog },
  describeNextStep,
}: ChangeEmailPanelProps) {
  const form = useSchemaForm(schema, { newEmail: '' });
  const [sentTo, setSentTo] = useState<string>();

  async function submit(body: NewEmail) {
    setSentTo(undefined);
    if (await mutateAsync(body)) {
      setSentTo(body.newEmail);
      form.resetField('newEmail');
    }
    // The dialog and the disabled button both lose the focus.
    form.setFocus('newEmail');
  }

  return (
    <Panel title="Email address" description={`You log in with ${email}.`}>
      <StatusMessage>{sentTo && describeNextStep(sentTo)}</StatusMessage>
      <Form form={form} onSubmit={submit} submitLabel="Send link">
        <TextField
          name="newEmail"
          label="New email address"
          hint="We send a link to it. Nothing changes until you confirm the address there."
          type="email"
          autoComplete="email"
        />
      </Form>
      <RecentLoginDialog {...recentLoginDialog} />
    </Panel>
  );
}
