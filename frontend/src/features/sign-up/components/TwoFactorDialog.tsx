import { useState } from 'react';
import { Dialog } from '../../../components/Dialog';
import { EmailCodesSetup } from '../../../components/EmailCodesSetup';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { TotpSetup } from '../../../components/TotpSetup';
import { useStartEmailCodes } from '../../../hooks/useStartEmailCodes';
import { useStartUserTotp } from '../../../hooks/useStartUserTotp';
import { TwoFactorMethods } from './TwoFactorMethods';

const DESCRIPTIONS = {
  NONE: 'With two-factor login (2FA), someone who learns your password still can’t log in. You can skip this.',
  TOTP: 'Add NCM to your authenticator app, then enter the code it shows.',
  EMAIL: 'We sent you an email with a code. Enter it to get a code by email at each login.',
};

interface TwoFactorDialogProps {
  onTurnOnTotp: (body: { code: string }) => Promise<unknown>;
  /** Called when email codes are on, and when the User doesn't want 2FA now. */
  onFinished: () => void;
}

export function TwoFactorDialog({ onTurnOnTotp, onFinished }: TwoFactorDialogProps) {
  const [method, setMethod] = useState<keyof typeof DESCRIPTIONS>('NONE');
  const totp = useStartUserTotp();
  const emailCodes = useStartEmailCodes();

  function goBack() {
    setMethod('NONE');
  }

  return (
    <>
      <Dialog
        title="Protect your account"
        description={DESCRIPTIONS[method]}
        isOpen
        onClose={onFinished}
      >
        {method === 'NONE' && (
          <TwoFactorMethods
            onChooseTotp={() => {
              totp.mutate(undefined, {
                onSuccess: (totpSetup) => {
                  if (totpSetup) setMethod('TOTP');
                },
              });
            }}
            onChooseEmail={() => {
              emailCodes.mutate(undefined, {
                onSuccess: (sentCode) => {
                  if (sentCode) setMethod('EMAIL');
                },
              });
            }}
            onDecline={onFinished}
            isStarting={totp.isPending || emailCodes.isPending}
            startError={totp.error ?? emailCodes.error}
          />
        )}
        {method === 'TOTP' && totp.data && (
          <TotpSetup
            totpSetup={totp.data}
            onTurnOn={onTurnOnTotp}
            backLabel="Back"
            onBack={goBack}
          />
        )}
        {method === 'EMAIL' && (
          <EmailCodesSetup onTurnedOn={onFinished} backLabel="Back" onBack={goBack} />
        )}
      </Dialog>
      <RecentLoginDialog {...totp.recentLoginDialog} />
      <RecentLoginDialog {...emailCodes.recentLoginDialog} />
    </>
  );
}
