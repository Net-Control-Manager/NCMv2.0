import type { ReactNode } from 'react';
import { z } from 'zod';
import { EmailField } from '../../../components/EmailField';
import { Form } from '../../../components/Form';
import { OtherActions } from '../../../components/OtherActions';
import { Panel } from '../../../components/Panel';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { emailRule } from '../../../lib/formRules';
import { type LoginAccount, usePasswordLogin } from '../hooks/usePasswordLogin';

const schema = z.object({
  email: emailRule,
  password: z.string().min(1, 'Enter your password.'),
});

interface PasswordPanelProps {
  account: LoginAccount;
  title: string;
  description: string;
  /** Links for someone who can't log in. */
  children: ReactNode;
}

export function PasswordPanel({ account, title, description, children }: PasswordPanelProps) {
  const form = useSchemaForm(schema, { email: '', password: '' });
  const { mutateAsync: logIn } = usePasswordLogin(account);

  return (
    <Panel title={title} description={description}>
      <Form form={form} onSubmit={logIn} submitLabel="Log in">
        <EmailField />
        <TextField
          name="password"
          label="Password"
          type="password"
          autoComplete="current-password"
        />
      </Form>
      <OtherActions>{children}</OtherActions>
    </Panel>
  );
}
