import { useState } from 'react';
import { requestUserEmailChange } from '../../../api';
import { Button } from '../../../components/Button';
import { EmailAddressDialog } from '../../../components/EmailAddressDialog';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';

export function ChangeUserEmail({ user, onDone }: UserActionProps) {
  const [isOpen, setIsOpen] = useState(false);
  const change = useUserAction((newEmail: string) =>
    requestUserEmailChange({ path: { id: user.id }, body: { newEmail } }),
  );

  return (
    <>
      <Button
        variant="secondary"
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Change email address
      </Button>
      {isOpen && (
        <EmailAddressDialog
          title="Change the email address"
          description={`The new address gets a link. The address changes when the User is logged in, opens that link within 24 hours and confirms it. We also tell ${user.email}.`}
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
