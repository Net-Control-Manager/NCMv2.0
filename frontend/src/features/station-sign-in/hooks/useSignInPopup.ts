import { useEffect, useState } from 'react';
import { useLocation } from 'react-router';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { useSession } from '../../../hooks/useSession';

/**
 * When the sign-in popup is open: by itself on the home page, until the guest closes it for this
 * visit (spec A2.5 AC13), and on any page whose address has `?signin` (spec A2B.1 AC6).
 */
export function useSignInPopup() {
  const { data: session } = useSession();
  const { pathname } = useLocation();
  const {
    isOpen: isInAddress,
    open,
    close: closeInAddress,
    removeFromAddress,
  } = useDialogAddress('signin');
  const [isClosedForVisit, setIsClosedForVisit] = useState(false);
  const isGuest = session?.visitor === 'GUEST';
  const isForSomeoneElse = isInAddress && !!session && !isGuest;

  // Otherwise the popup would open when this visitor signs out.
  useEffect(() => {
    if (isForSomeoneElse) removeFromAddress();
  }, [isForSomeoneElse, removeFromAddress]);

  function close() {
    setIsClosedForVisit(true);
    closeInAddress();
  }

  /** On the way to the login page. Back on the home page, the popup opens again. */
  function leaveForLogin() {
    setIsClosedForVisit(false);
  }

  function endAfterSignIn() {
    setIsClosedForVisit(false);
    closeInAddress();
  }

  return {
    isGuest,
    isOpen: isInAddress || (pathname === '/' && !isClosedForVisit),
    open,
    close,
    leaveForLogin,
    endAfterSignIn,
  };
}
