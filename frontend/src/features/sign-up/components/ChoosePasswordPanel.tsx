import { z } from 'zod';
import type { CompleteSignUpRequest } from '../../../api';
import { Form } from '../../../components/Form';
import { NewPasswordFields } from '../../../components/NewPasswordFields';
import { Panel } from '../../../components/Panel';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { newPasswordSchema } from '../../../lib/formRules';

/** The backend's rule for phone numbers, or empty. */
const PHONE_NUMBER = /^([+(\d][\d ().-]{4,29})?$/;

const schema = newPasswordSchema.safeExtend({
  phoneNumber: z
    .string()
    .trim()
    .regex(PHONE_NUMBER, 'Enter a phone number, such as +1 555 123 4567, or leave this empty.'),
});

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
        <NewPasswordFields />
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
