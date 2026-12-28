import type { CompleteSignUpRequest } from '../../../api';
import { Form } from '../../../components/Form';
import { NewPasswordFields } from '../../../components/NewPasswordFields';
import { Panel } from '../../../components/Panel';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { newPasswordSchema, phoneNumberRule } from '../../../lib/formRules';

const schema = newPasswordSchema.safeExtend({ phoneNumber: phoneNumberRule });

interface ChoosePasswordPanelProps {
  onSubmit: (choices: Omit<CompleteSignUpRequest, 'token'>) => Promise<unknown>;
}

export function ChoosePasswordPanel({ onSubmit }: ChoosePasswordPanelProps) {
  const form = useSchemaForm(schema, { newPassword: '', repeatedPassword: '', phoneNumber: '' });

  return (
    <Panel title="Choose your password" description="Then your account is ready.">
      <Form
        form={form}
        onSubmit={({ newPassword, phoneNumber }) =>
          onSubmit({ password: newPassword, phoneNumber: phoneNumber || undefined })
        }
        submitLabel="Create account"
      >
        <NewPasswordFields autoFocus />
        <TextField
          name="phoneNumber"
          label="Phone number (optional)"
          type="tel"
          autoComplete="tel"
        />
      </Form>
    </Panel>
  );
}
