import { z } from 'zod';
import type { CompleteAdminSetupRequest } from '../../../api';
import { AuthenticatorAppSetup } from '../../../components/AuthenticatorAppSetup';
import { Form } from '../../../components/Form';
import { NewPasswordFields } from '../../../components/NewPasswordFields';
import { TextField } from '../../../components/TextField';
import { TotpCodeField } from '../../../components/TotpCodeField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { codeRule, newPasswordSchema } from '../../../lib/formRules';

const schema = newPasswordSchema.safeExtend({
  firstName: z.string().trim().min(1, 'Enter your first name.'),
  lastName: z.string().trim().min(1, 'Enter your last name.'),
  code: codeRule,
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
      <NewPasswordFields />
      <TextField name="firstName" label="First name" autoComplete="given-name" />
      <TextField name="lastName" label="Last name" autoComplete="family-name" />
      <AuthenticatorAppSetup account="ADMIN" />
      <TotpCodeField />
    </Form>
  );
}
