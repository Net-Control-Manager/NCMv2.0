import { useState } from 'react';
import { inviteAdmin } from '../../../api';
import { Button } from '../../../components/Button';
import { useAdminAction } from '../../../hooks/useAdminAction';
import { EmailAddressDialog } from '../../../components/EmailAddressDialog';

/** The button and dialog to add an Admin. */
export function InviteAdmin({ onDone }: { onDone: (message: string) => void }) {
  const [isOpen, setIsOpen] = useState(false);
  const invite = useAdminAction((email: string) => inviteAdmin({ body: { email } }));

  return (
    <>
      <Button
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Invite an Admin
      </Button>
      {isOpen && (
        <EmailAddressDialog
          title="Invite an Admin"
          description="They get a link that works for 24 hours, and set up their account with it. Inviting someone again replaces their link. An Admin can do everything on these pages."
          label="Email address"
          name="email"
          action={invite}
          onSent={(email) => {
            onDone(`An invitation is on its way to ${email}.`);
          }}
          onClose={() => {
            setIsOpen(false);
          }}
        />
      )}
    </>
  );
}
