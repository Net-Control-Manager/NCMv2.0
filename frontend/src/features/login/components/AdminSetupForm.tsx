import { z } from 'zod';
import type { CompleteAdminSetupRequest } from '../../../api';
import { Form } from '../../../components/Form';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { AuthenticatorAppSetup } from './AuthenticatorAppSetup';
import { TotpCodeField } from '../../../components/TotpCodeField';

const MIN_PASSWORD_CHARACTERS = 12;

const schema = z
  .object({
    newPassword: z
      .string()
      .refine(
        (password) => Array.from(password).length >= MIN_PASSWORD_CHARACTERS,
        'Use at least 12 characters.',
      ),
    repeatedPassword: z.string(),
    firstName: z.string().trim().min(1, 'Enter your first name.'),
    lastName: z.string().trim().min(1, 'Enter your last name.'),
    code: z.string().trim().min(1, 'Enter the code that your app shows.'),
  })
  .refine(({ newPassword, repeatedPassword }) => newPassword === repeatedPassword, {
    path: ['repeatedPassword'],
    error: 'The two passwords are different.',
  });

interface AdminSetupFormProps {
  onSubmit: (request: CompleteAdminSetupRequest) => Promise<unknown>;
}

export function AdminSetupForm({ onSubmit }: AdminSetupFormProps) {
  const form = useSchemaForm(schema, {
    newPassword: '',
    repeatedPassword: '',
    firstName: '',
    lastName: '',
    code: '',
  });

  return (
    <Form
      form={form}
      onSubmit={({ newPassword, firstName, lastName, code }) =>
        onSubmit({ newPassword, firstName, lastName, code })
      }
      submitLabel="Finish setup"
    >
      <TextField
        name="newPassword"
        label="New password"
        hint="At least 12 characters."
        type="password"
        autoComplete="new-password"
        autoFocus
      />
      <TextField
        name="repeatedPassword"
        label="Repeat the new password"
        type="password"
        autoComplete="new-password"
      />
      <TextField name="firstName" label="First name" autoComplete="given-name" />
      <TextField name="lastName" label="Last name" autoComplete="family-name" />
      <AuthenticatorAppSetup />
      <TotpCodeField />
    </Form>
  );
}
