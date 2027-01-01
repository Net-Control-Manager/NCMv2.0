import { Button } from '../../../components/Button';
import { Dialog } from '../../../components/Dialog';
import { useSignInPopup } from '../hooks/useSignInPopup';
import { SignInOptions } from './SignInOptions';

/** How a guest chooses who they are (spec A2.5 AC13), with a button that opens it on every page. */
export function SignInPopup({ onOpen }: { onOpen?: () => void }) {
  const { isGuest, isOpen, open, close, leaveForLogin, endAfterSignIn } = useSignInPopup();

  if (!isGuest) return null;
  return (
    <>
      <Button
        variant="secondary"
        onClick={() => {
          // First, because the popup gives the focus back to what has it when it opens.
          onOpen?.();
          open();
        }}
      >
        Sign in
      </Button>
      <Dialog
        title="Welcome to NCM!"
        description="Please select an option to continue."
        isWide
        isOpen={isOpen}
        onClose={close}
      >
        <SignInOptions onBrowse={close} onLogin={leaveForLogin} onSignedIn={endAfterSignIn} />
      </Dialog>
    </>
  );
}
