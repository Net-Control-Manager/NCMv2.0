import { Form } from '../../../components/Form';
import { NewPasswordFields } from '../../../components/NewPasswordFields';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { newPasswordSchema } from '../../../lib/formRules';
import { adminSetupRules } from '../adminSetupRules';
import { AdminSetupFields } from './AdminSetupFields';
import type { AdminSetupFormProps } from './AdminSetupForm';

const schema = newPasswordSchema.safeExtend(adminSetupRules);

/** For the first Admin, who logged in with a password from the settings file. */
export function AdminSetupWithPasswordForm({ setup, onSubmit }: AdminSetupFormProps) {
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
      <NewPasswordFields autoFocus />
      <AdminSetupFields setup={setup} />
    </Form>
  );
}
