import { z } from 'zod';
import { Dialog } from './Dialog';
import { Form } from './Form';
import { RecentLoginDialog } from './RecentLoginDialog';
import { TextField } from './TextField';
import type { useAdminAction } from '../hooks/useAdminAction';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { emailRule } from '../lib/formRules';

interface EmailAddressDialogProps {
  title: string;
  description: string;
  label: string;
  /** The field of the API's request, so its message appears there. */
  name: 'email' | 'newEmail';
  /** Sends an email to the address. */
  action: ReturnType<typeof useAdminAction<string>>;
  onSent: (email: string) => void;
  onClose: () => void;
}

/** Asks for the address of someone else. Render it only while it is open, so it starts empty. */
export function EmailAddressDialog({
  title,
  description,
  label,
  name,
  action: { mutateAsync, recentLoginDialog },
  onSent,
  onClose,
}: EmailAddressDialogProps) {
  const form = useSchemaForm(z.record(z.string(), emailRule), { [name]: '' });

  async function send({ [name]: email = '' }: Record<string, string>) {
    if (!(await mutateAsync(email))) return;
    onSent(email);
    onClose();
  }

  return (
    <>
      <Dialog title={title} description={description} isOpen onClose={onClose}>
        <Form form={form} onSubmit={send} submitLabel="Send email">
          <TextField name={name} label={label} type="email" autoComplete="off" autoFocus />
        </Form>
      </Dialog>
      <RecentLoginDialog {...recentLoginDialog} />
    </>
  );
}
