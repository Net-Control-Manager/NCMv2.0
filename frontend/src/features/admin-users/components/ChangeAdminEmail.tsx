import { useState } from 'react';
import { type AdminResponse, requestAdminEmailChange } from '../../../api';
import { Button } from '../../../components/Button';
import { useAdminAction } from '../../../hooks/useAdminAction';
import { EmailAddressDialog } from '../../../components/EmailAddressDialog';

interface ChangeAdminEmailProps {
  admin: AdminResponse;
  onDone: (message: string) => void;
}

/** The button and dialog to change the address of an Admin. */
export function ChangeAdminEmail({ admin, onDone }: ChangeAdminEmailProps) {
  const [isOpen, setIsOpen] = useState(false);
  const change = useAdminAction((newEmail: string) =>
    requestAdminEmailChange({ path: { id: admin.id }, body: { newEmail } }),
  );

  return (
    <>
      <Button
        variant="secondary"
        aria-label={`Change email address of ${admin.email}`}
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Email
      </Button>
      {isOpen && (
        <EmailAddressDialog
          title="Change the email address"
          description={`The new address gets a link. The address changes when this Admin is logged in, opens that link within 24 hours and confirms it. We also tell ${admin.email}.`}
          label="New email address"
          name="newEmail"
          action={change}
          onSent={(email) => {
            onDone(`A link is on its way to ${email}. Nothing changes until it is confirmed.`);
          }}
          onClose={() => {
            setIsOpen(false);
          }}
        />
      )}
    </>
  );
}
