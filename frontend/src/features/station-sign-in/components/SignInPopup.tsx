import { useState } from 'react';
import { useLocation } from 'react-router';
import { Button } from '../../../components/Button';
import { Dialog } from '../../../components/Dialog';
import { useSession } from '../../../hooks/useSession';
import { SignInOptions } from './SignInOptions';

/**
 * How a guest chooses who they are (spec A2.5 AC13). Opens by itself on the home page, until the
 * guest closes it for this visit, and from its button on every page.
 */
export function SignInPopup() {
  const { data: session } = useSession();
  const { pathname } = useLocation();
  const [choice, setChoice] = useState<'open' | 'closed'>();

  function close() {
    setChoice('closed');
  }

  if (session?.visitor !== 'GUEST') return null;
  return (
    <>
      <Button
        variant="secondary"
        onClick={() => {
          setChoice('open');
        }}
      >
        Sign in
      </Button>
      <Dialog
        title="Welcome to NCM!"
        description="Please select an option to continue."
        isWide
        isOpen={choice ? choice === 'open' : pathname === '/'}
        onClose={close}
      >
        <SignInOptions
          onBrowse={close}
          onLeave={() => {
            setChoice(undefined);
          }}
        />
      </Dialog>
    </>
  );
}
