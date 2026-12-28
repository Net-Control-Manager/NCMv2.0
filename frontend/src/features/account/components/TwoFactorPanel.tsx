import { useState } from 'react';
import { Panel } from '../../../components/Panel';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { RecoveryCodesPanel } from '../../../components/RecoveryCodesPanel';
import { useSession } from '../../../hooks/useSession';
import { useTurnOnTotp } from '../../../hooks/useTurnOnTotp';
import { AuthenticatorAppMethod } from './AuthenticatorAppMethod';
import { EmailCodesMethod } from './EmailCodesMethod';

export function TwoFactorPanel() {
  const { data: session } = useSession();
  const totp = useTurnOnTotp();
  const [isAppJustSetUp, setIsAppJustSetUp] = useState(false);
  const methods = session?.secondStepMethods ?? [];
  const hasApp = methods.includes('TOTP');
  const hasEmailCodes = methods.includes('EMAIL');

  if (totp.data) {
    return (
      <RecoveryCodesPanel
        codes={totp.data.codes}
        onSaved={() => {
          setIsAppJustSetUp(true);
          totp.reset();
        }}
      />
    );
  }
  return (
    <Panel
      title="Two-factor login (2FA)"
      description="Each login then also needs a code, so your password alone isn't enough. You can turn on both methods and choose one at each login."
    >
      <AuthenticatorAppMethod
        isOn={hasApp}
        isOnlyMethod={!hasEmailCodes}
        onTurnOn={totp.mutateAsync}
        isTurningOn={totp.isPending}
        hasFocus={isAppJustSetUp}
      />
      <EmailCodesMethod isOn={hasEmailCodes} isOnlyMethod={!hasApp} />
      <RecentLoginDialog {...totp.recentLoginDialog} />
    </Panel>
  );
}
