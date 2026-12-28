import { useState } from 'react';
import { Button } from '../../../components/Button';
import { Dialog } from '../../../components/Dialog';
import { EmailCodesSetup } from '../../../components/EmailCodesSetup';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { useStartEmailCodes } from '../../../hooks/useStartEmailCodes';
import { TurnOffMethodDialog } from './TurnOffMethodDialog';
import { TwoFactorMethod } from './TwoFactorMethod';

interface EmailCodesMethodProps {
  isOn: boolean;
  isOnlyMethod: boolean;
}

export function EmailCodesMethod({ isOn, isOnlyMethod }: EmailCodesMethodProps) {
  const [isTurningOff, setIsTurningOff] = useState(false);
  const firstCode = useStartEmailCodes();

  return (
    <TwoFactorMethod
      name="Codes by email"
      isOn={isOn}
      explanation="We send a code to your email address when you ask for it."
      error={firstCode.error}
    >
      {/* One button for both, so it still has the focus after a change. */}
      <Button
        variant={isOn ? 'secondary' : 'primary'}
        isBusy={firstCode.isPending}
        onClick={() => {
          if (isOn) setIsTurningOff(true);
          else firstCode.mutate();
        }}
      >
        {isOn ? 'Turn off email codes' : 'Turn on email codes'}
      </Button>
      <Dialog
        title="Turn on codes by email"
        description="We sent you an email with a code. Enter it to get a code by email at each login."
        isOpen={!!firstCode.data}
        onClose={firstCode.reset}
      >
        <EmailCodesSetup onTurnedOn={firstCode.reset} backLabel="Cancel" onBack={firstCode.reset} />
      </Dialog>
      <RecentLoginDialog {...firstCode.recentLoginDialog} />
      <TurnOffMethodDialog
        method="EMAIL"
        isOnlyMethod={isOnlyMethod}
        isOpen={isTurningOff}
        onClose={() => {
          setIsTurningOff(false);
        }}
      />
    </TwoFactorMethod>
  );
}
