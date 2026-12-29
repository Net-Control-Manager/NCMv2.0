import type { AdminResponse } from '../../../api';
import {
  adminDetailsSchema,
  detailsOf,
  useChangeAdminDetails,
} from '../../../hooks/useChangeAdminDetails';
import { useRowEditor } from '../../../hooks/useRowEditor';

/** Edits the name and phone number of an Admin in the table (spec A2.7 AC28). */
export function useAdminEditor() {
  const { mutateAsync: save, recentLoginDialog } = useChangeAdminDetails();
  const { startEditing, rowEditor } = useRowEditor(adminDetailsSchema, (id, details) =>
    save({ id, details }),
  );

  return {
    editAdmin: (admin: AdminResponse) => {
      startEditing(admin.id, detailsOf(admin));
    },
    rowEditor,
    recentLoginDialog,
  };
}
