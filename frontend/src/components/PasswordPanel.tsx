import type { ReactNode } from 'react';
import { z } from 'zod';
import { CurrentPasswordField } from './CurrentPasswordField';
import { EmailField } from './EmailField';
import { Form } from './Form';
import { OtherActions } from './OtherActions';
import { Panel } from './Panel';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { emailRule, passwordRule } from '../lib/formRules';
import { type LoginAccount, usePasswordLogin } from '../hooks/usePasswordLogin';

const schema = z.object({
  email: emailRule,
  password: passwordRule,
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
        <CurrentPasswordField />
      </Form>
      <OtherActions>{children}</OtherActions>
    </Panel>
  );
}
