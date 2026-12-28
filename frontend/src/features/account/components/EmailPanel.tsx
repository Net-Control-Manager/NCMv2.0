import { useState } from 'react';
import { z } from 'zod';
import { requestEmailChange } from '../../../api';
import { Form } from '../../../components/Form';
import { Panel } from '../../../components/Panel';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { StatusMessage } from '../../../components/StatusMessage';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';
import { emailRule } from '../../../lib/formRules';

const schema = z.object({ newEmail: emailRule });

type NewEmail = z.infer<typeof schema>;

/** The new address counts only after its link is opened (spec A2.2 AC15). */
export function EmailPanel({ email }: { email: string }) {
  const form = useSchemaForm(schema, { newEmail: '' });
  const [sentTo, setSentTo] = useState<string>();
  const { mutateAsync: requestChange, recentLoginDialog } = useSensitiveAction((body: NewEmail) =>
    requestEmailChange({ body }),
  );

  async function submit(body: NewEmail) {
    setSentTo(undefined);
    if (await requestChange(body)) {
      setSentTo(body.newEmail);
      form.resetField('newEmail');
    }
    // The dialog and the disabled button both lose the focus.
    form.setFocus('newEmail');
  }

  return (
    <Panel title="Email address" description={`You log in with ${email}.`}>
      <StatusMessage>
        {/* The API doesn't tell whether the address has an account, so this can't either. */}
        {sentTo &&
          `Check your email. If ${sentTo} can be used, a link is on its way to it. Your address changes when you open that link within 24 hours and confirm. We also wrote to ${email} about this.`}
      </StatusMessage>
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
