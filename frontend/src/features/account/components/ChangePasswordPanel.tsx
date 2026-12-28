import { useState } from 'react';
import type { z } from 'zod';
import { Form } from '../../../components/Form';
import { NewPasswordFields } from '../../../components/NewPasswordFields';
import { Panel } from '../../../components/Panel';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { StatusMessage } from '../../../components/StatusMessage';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { newPasswordSchema } from '../../../lib/formRules';
import { useChangePassword } from '../hooks/useChangePassword';

export function ChangePasswordPanel() {
  const form = useSchemaForm(newPasswordSchema, { newPassword: '', repeatedPassword: '' });
  const [isChanged, setIsChanged] = useState(false);
  const { changePassword, recentLoginDialog } = useChangePassword();

  async function submit({ newPassword }: z.infer<typeof newPasswordSchema>) {
    setIsChanged(false);
    if (await changePassword(newPassword)) {
      form.resetField('newPassword');
      form.resetField('repeatedPassword');
      setIsChanged(true);
    }
    form.setFocus('newPassword');
  }

  return (
    <Panel
      title="Password"
      description="A new password logs you out in every other browser and cancels an email change you haven't confirmed yet."
    >
      <StatusMessage>{isChanged && 'Your password is changed.'}</StatusMessage>
      <Form form={form} onSubmit={submit} submitLabel="Change password">
        <NewPasswordFields />
      </Form>
      <RecentLoginDialog {...recentLoginDialog} />
    </Panel>
  );
}
