import { useState } from 'react';
import { Navigate } from 'react-router';
import { Panel } from '../../../components/Panel';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { RecoveryCodesPanel } from '../../../components/RecoveryCodesPanel';
import { useTurnOnTotp } from '../../../hooks/useTurnOnTotp';
import { TwoFactorDialog } from './TwoFactorDialog';

/** Offers 2FA to a new User, who then goes to the home page either way (spec A2.2 AC10). */
export function TwoFactorOffer() {
  const [isAnswered, setIsAnswered] = useState(false);
  const {
    data: recoveryCodes,
    mutateAsync: turnOnTotp,
    isPending,
    recentLoginDialog,
  } = useTurnOnTotp();

  function finish() {
    setIsAnswered(true);
  }

  if (isAnswered) return <Navigate to="/" replace />;
  if (recoveryCodes) return <RecoveryCodesPanel codes={recoveryCodes.codes} onSaved={finish} />;
  return (
    <>
      <Panel title="Your account is ready" description="You are logged in." />
      <TwoFactorDialog
        onTurnOnTotp={turnOnTotp}
        onFinished={() => {
          // Leaving now would lose the recovery codes that are on their way.
          if (!isPending) finish();
        }}
      />
      <RecentLoginDialog {...recentLoginDialog} />
    </>
  );
}
