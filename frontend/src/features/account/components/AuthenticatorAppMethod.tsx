import { useState } from 'react';
import { Button } from '../../../components/Button';
import { Dialog } from '../../../components/Dialog';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { TotpSetup } from '../../../components/TotpSetup';
import { useStartUserTotp } from '../../../hooks/useStartUserTotp';
import { TurnOffMethodDialog } from './TurnOffMethodDialog';
import { TwoFactorMethod } from './TwoFactorMethod';

interface AuthenticatorAppMethodProps {
  isOn: boolean;
  isOnlyMethod: boolean;
  onTurnOn: (body: { code: string }) => Promise<unknown>;
  isTurningOn: boolean;
  /** Whether it starts with the focus. */
  hasFocus: boolean;
}

export function AuthenticatorAppMethod({
  isOn,
  isOnlyMethod,
  onTurnOn,
  isTurningOn,
  hasFocus,
}: AuthenticatorAppMethodProps) {
  const [isTurningOff, setIsTurningOff] = useState(false);
  const setup = useStartUserTotp();

  function closeSetup() {
    // Leaving now would lose the recovery codes that are on their way.
    if (!isTurningOn) setup.reset();
  }

  return (
    <TwoFactorMethod
      name="Authenticator app"
      isOn={isOn}
      explanation="An app on your phone shows the codes. It also works when you can't reach your email."
      error={setup.error}
    >
      <Button
        variant={isOn ? 'secondary' : 'primary'}
        isBusy={setup.isPending}
        autoFocus={hasFocus}
        onClick={() => {
          setup.mutate();
        }}
      >
        {isOn ? 'Change app' : 'Set up an app'}
      </Button>
      {isOn && (
        <Button
          variant="secondary"
          onClick={() => {
            setIsTurningOff(true);
          }}
        >
          Turn off app
        </Button>
      )}
      <Dialog
        title={isOn ? 'Change your authenticator app' : 'Set up an authenticator app'}
        description={
          isOn
            ? 'Add NCM to the new app, then enter the code it shows. Until then, your current app and recovery codes keep working.'
            : 'Add NCM to your authenticator app, then enter the code it shows.'
        }
        isOpen={!!setup.data}
        onClose={closeSetup}
      >
        {setup.data && (
          <TotpSetup
            totpSetup={setup.data}
            onTurnOn={onTurnOn}
            backLabel="Cancel"
            onBack={closeSetup}
          />
        )}
      </Dialog>
      <RecentLoginDialog {...setup.recentLoginDialog} />
      <TurnOffMethodDialog
        method="TOTP"
        isOnlyMethod={isOnlyMethod}
        isOpen={isTurningOff}
        onClose={() => {
          setIsTurningOff(false);
        }}
      />
    </TwoFactorMethod>
  );
}
