import { Form } from '../../../components/Form';
import { NewPasswordFields } from '../../../components/NewPasswordFields';
import { Panel } from '../../../components/Panel';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { newPasswordSchema } from '../../../lib/formRules';

interface NewPasswordPanelProps {
  onSubmit: (password: string) => Promise<unknown>;
}

export function NewPasswordPanel({ onSubmit }: NewPasswordPanelProps) {
  const form = useSchemaForm(newPasswordSchema, { newPassword: '', repeatedPassword: '' });

  return (
    <Panel
      title="Choose a new password"
      description="This logs you out everywhere. Two-factor login stays on."
    >
      <Form
        form={form}
        onSubmit={({ newPassword }) => onSubmit(newPassword)}
        submitLabel="Change password"
      >
        <NewPasswordFields autoFocus />
      </Form>
    </Panel>
  );
}
