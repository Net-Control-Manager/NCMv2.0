import { z } from 'zod';
import { type AdminResponse, changeAdmin } from '../../../api';
import { useRowEditor } from '../../../hooks/useRowEditor';
import { phoneNumberRule } from '../../../lib/formRules';
import { useAdminAction } from './useAdminAction';

const schema = z.object({
  firstName: z.string().trim().min(1, 'Enter the first name.'),
  lastName: z.string().trim().min(1, 'Enter the last name.'),
  phoneNumber: phoneNumberRule,
});

type AdminDetails = z.infer<typeof schema>;

/** Edits the name and phone number of an Admin in the table (spec A2.7 AC28). */
export function useAdminEditor() {
  const { mutateAsync: save, recentLoginDialog } = useAdminAction(
    ({ id, details }: { id: string; details: AdminDetails }) =>
      changeAdmin({
        path: { id },
        // The API removes the number if there is none in the request.
        body: { ...details, phoneNumber: details.phoneNumber || undefined },
      }),
  );
  const { startEditing, rowEditor } = useRowEditor(schema, (id, details) => save({ id, details }));

  return {
    editAdmin: ({ id, firstName, lastName, phoneNumber }: AdminResponse) => {
      startEditing(id, {
        firstName: firstName ?? '',
        lastName: lastName ?? '',
        phoneNumber: phoneNumber ?? '',
      });
    },
    rowEditor,
    recentLoginDialog,
  };
}
