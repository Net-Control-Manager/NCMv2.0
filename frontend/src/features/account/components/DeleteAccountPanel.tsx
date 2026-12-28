import { useState } from 'react';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Panel } from '../../../components/Panel';
import { useDeleteAccount } from '../hooks/useDeleteAccount';
import { SensitiveActionDialog } from './SensitiveActionDialog';

/** Deleting keeps the data, and only an Admin can undo it (spec A2.2 AC7, AC16). Say so. */
export function DeleteAccountPanel({ email }: { email: string }) {
  const [isAsking, setIsAsking] = useState(false);
  const deletion = useDeleteAccount();

  return (
    <Panel
      title="Delete account"
      description="You can no longer log in, but NCM keeps your account's data."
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
        description={`You are logged out everywhere and can't log in again. NCM keeps your account's data, and only an Admin can restore the account. ${email} can't be used to sign up again. We send an email about the deletion to that address.`}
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
