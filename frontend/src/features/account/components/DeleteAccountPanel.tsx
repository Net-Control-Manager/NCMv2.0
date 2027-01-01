import { useState } from 'react';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Panel } from '../../../components/Panel';
import { useDeleteAccount } from '../hooks/useDeleteAccount';
import { SensitiveActionDialog } from '../../../components/SensitiveActionDialog';

/** Deleting keeps the data, and only an Admin can undo it (spec A2.2 AC7, AC16). Say so. */
export function DeleteAccountPanel({ email }: { email: string }) {
  const [isAsking, setIsAsking] = useState(false);
  const deletion = useDeleteAccount();

  return (
    <Panel
      title="Delete account"
      description="You can no longer log in, and your Stations are released, but NCM keeps your account's other data."
    >
      <ButtonRow>
        <Button
          variant="danger"
          onClick={() => {
            setIsAsking(true);
          }}
        >
          Delete account
        </Button>
      </ButtonRow>
      <SensitiveActionDialog
        title="Delete your account?"
        description={`You are logged out everywhere and can't log in again. Your Stations are released, and their contact details and credentials are erased. NCM keeps your account's other data, and only an Admin can restore the account. ${email} can't be used to sign up again. We send an email about the deletion to that address.`}
        confirmLabel="Delete my account"
        action={deletion}
        isOpen={isAsking}
        onClose={() => {
          setIsAsking(false);
        }}
      />
    </Panel>
  );
}
