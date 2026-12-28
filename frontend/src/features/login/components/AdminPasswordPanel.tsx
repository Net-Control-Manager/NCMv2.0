import { z } from 'zod';
import { Form } from '../../../components/Form';
import { Panel } from '../../../components/Panel';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useLogInAdmin } from '../hooks/useLogInAdmin';

const schema = z.object({
  email: z.email('Enter your email address.'),
  password: z.string().min(1, 'Enter your password.'),
});

export function AdminPasswordPanel() {
  const form = useSchemaForm(schema, { email: '', password: '' });
  const { mutateAsync: logIn } = useLogInAdmin();

  return (
    <Panel title="Log in" description="For administrators of NCM only.">
      <Form form={form} onSubmit={logIn} submitLabel="Log in">
        <TextField
          name="email"
          label="Email address"
          type="email"
          autoComplete="username"
          autoFocus
        />
        <TextField
          name="password"
          label="Password"
          type="password"
          autoComplete="current-password"
        />
      </Form>
    </Panel>
  );
}
