import { useState } from 'react';
import { Button } from '../../../components/Button';
import type { UserActionProps } from '../userActionProps';
import { RemoveAppDialog } from './RemoveAppDialog';

export function RemoveAuthenticatorApp({ user, onDone }: UserActionProps) {
  const [isOpen, setIsOpen] = useState(false);

  return (
    <>
      <Button
        variant="secondary"
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Remove authenticator app
      </Button>
      {isOpen && (
        <RemoveAppDialog
          user={user}
          onDone={onDone}
          onClose={() => {
            setIsOpen(false);
          }}
        />
      )}
    </>
  );
}
