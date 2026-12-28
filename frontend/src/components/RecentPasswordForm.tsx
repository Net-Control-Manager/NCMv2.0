import { z } from 'zod';
import { useAccount } from '../hooks/useAccount';
import { usePasswordLogin } from '../hooks/usePasswordLogin';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { passwordRule } from '../lib/formRules';
import { CurrentPasswordField } from './CurrentPasswordField';
import { Form } from './Form';

const schema = z.object({ password: passwordRule });

/** Logs a User without 2FA in again, which is how they confirm who they are. */
export function RecentPasswordForm({ onAccepted }: { onAccepted: () => void }) {
  const form = useSchemaForm(schema, { password: '' });
  const { data: account } = useAccount();
  const { mutateAsync: logIn } = usePasswordLogin('USER');

  if (!account) return <p role="status">Loading…</p>;
  return (
    <Form
      form={form}
      onSubmit={({ password }) => logIn({ email: account.email, password }).then(onAccepted)}
      submitLabel="Continue"
    >
      <CurrentPasswordField autoFocus />
    </Form>
  );
}
