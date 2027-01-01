import { z } from 'zod';
import { removeUserAuthenticatorApp } from '../../../api';
import { CheckboxField } from '../../../components/CheckboxField';
import { Dialog } from '../../../components/Dialog';
import { Form } from '../../../components/Form';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';

const schema = z.object({
  isIdentityChecked: z.boolean().refine(Boolean, 'Check first who the User is.'),
});

interface RemoveAppDialogProps extends UserActionProps {
  onClose: () => void;
}

/** The Admin must confirm that they checked who the User is (spec A2.7 AC7). */
export function RemoveAppDialog({ user, onDone, onClose }: RemoveAppDialogProps) {
  const form = useSchemaForm(schema, { isIdentityChecked: false });
  const { mutateAsync, recentLoginDialog } = useUserAction((body: z.infer<typeof schema>) =>
    removeUserAuthenticatorApp({ path: { id: user.id }, body }),
  );
  const rest = user.usesEmailCodes
    ? 'Codes by email stay on.'
    : 'Then the password alone is enough to log in.';

  async function remove(body: z.infer<typeof schema>) {
    if (await mutateAsync(body)) onDone(`The authenticator app of ${user.email} is removed.`);
  }

  return (
    <>
      <Dialog
        title="Remove the authenticator app?"
        description={`The app and the recovery codes of ${user.email} stop working, and the User is logged out everywhere. ${rest} We tell the User by email.`}
        isOpen
        onClose={onClose}
      >
        <Form form={form} onSubmit={remove} submitLabel="Remove authenticator app">
          <CheckboxField
            name="isIdentityChecked"
            label="I checked that this request really comes from the User"
          />
        </Form>
      </Dialog>
      <RecentLoginDialog {...recentLoginDialog} />
    </>
  );
}
