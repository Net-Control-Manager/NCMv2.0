import type { ReactNode } from 'react';
import { z } from 'zod';
import { CallsignField } from '../../../components/CallsignField';
import { Form } from '../../../components/Form';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { callsignRule } from '../../../lib/formRules';
import { type CallsignKind, useCallsignSignIn } from '../hooks/useCallsignSignIn';

const schema = z.object({ callsign: callsignRule });

interface CallsignFormProps {
  kind: CallsignKind;
  label: string;
  submitLabel: ReactNode;
  onSignedIn: () => void;
}

export function CallsignForm({ kind, label, submitLabel, onSignedIn }: CallsignFormProps) {
  const form = useSchemaForm(schema, { callsign: '' });
  const { mutateAsync: signIn } = useCallsignSignIn(kind);

  async function submit({ callsign }: z.infer<typeof schema>) {
    await signIn(callsign);
    onSignedIn();
  }

  return (
    <Form form={form} onSubmit={submit} submitLabel={submitLabel} isInline>
      <CallsignField label={label} isLabelHidden />
    </Form>
  );
}
