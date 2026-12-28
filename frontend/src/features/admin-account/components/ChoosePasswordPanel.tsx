import { Form } from '../../../components/Form';
import { NewPasswordFields } from '../../../components/NewPasswordFields';
import { Panel } from '../../../components/Panel';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { newPasswordSchema } from '../../../lib/formRules';

interface ChoosePasswordPanelProps {
  onSubmit: (password: string) => Promise<unknown>;
}

export function ChoosePasswordPanel({ onSubmit }: ChoosePasswordPanelProps) {
  const form = useSchemaForm(newPasswordSchema, { newPassword: '', repeatedPassword: '' });

  return (
    <Panel
      title="Choose your password"
      description="For your Admin account only. In the next step you enter your name and set up an authenticator app on your phone."
    >
      <Form
        form={form}
        onSubmit={({ newPassword }) => onSubmit(newPassword)}
        submitLabel="Continue"
      >
        <NewPasswordFields autoFocus />
      </Form>
    </Panel>
  );
}
