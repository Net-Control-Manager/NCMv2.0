import { useState } from 'react';
import { type AdminResponse, removeAdmin } from '../../../api';
import { Button } from '../../../components/Button';
import { SensitiveActionDialog } from '../../../components/SensitiveActionDialog';
import { useAdminAction } from '../../../hooks/useAdminAction';

/** The button and dialog to remove an Admin. */
export function RemoveAdmin({ admin: { id, email } }: { admin: AdminResponse }) {
  const [isOpen, setIsOpen] = useState(false);

  return (
    <>
      <Button
        variant="secondary"
        aria-label={`Remove ${email}`}
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Remove
      </Button>
      <SensitiveActionDialog
        title="Remove this Admin?"
        description={`${email} is logged out at once and can't log in again. An open invitation stops working. The records of what they did stay.`}
        confirmLabel="Remove Admin"
        action={useAdminAction(() => removeAdmin({ path: { id } }))}
        isOpen={isOpen}
        onClose={() => {
          setIsOpen(false);
        }}
      />
    </>
  );
}
