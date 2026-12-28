import { useState } from 'react';
import { Dialog } from '../../../components/Dialog';
import { useStartEmailCodes } from '../hooks/useStartEmailCodes';
import { EmailCodesSetup } from './EmailCodesSetup';
import { TotpSetup } from './TotpSetup';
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
  const [sentCodes, setSentCodes] = useState(0);
  const emailCode = useStartEmailCodes();

  function sendCode() {
    emailCode.mutate(undefined, {
      onSuccess: () => {
        setMethod('EMAIL');
        setSentCodes((count) => count + 1);
      },
    });
  }

  function goBack() {
    setMethod('NONE');
  }

  return (
    <Dialog
      title="Protect your account"
      description={DESCRIPTIONS[method]}
      isOpen
      onClose={onFinished}
    >
      {method === 'NONE' && (
        <TwoFactorMethods
          onChooseTotp={() => {
            setMethod('TOTP');
          }}
          onChooseEmail={sendCode}
          onDecline={onFinished}
          isSending={emailCode.isPending}
          sendError={emailCode.error}
        />
      )}
      {method === 'TOTP' && <TotpSetup onTurnOn={onTurnOnTotp} onBack={goBack} />}
      {method === 'EMAIL' && (
        <EmailCodesSetup
          key={sentCodes}
          onTurnedOn={onFinished}
          onSendAgain={sendCode}
          isSending={emailCode.isPending}
          sendError={emailCode.error}
          onBack={goBack}
        />
      )}
    </Dialog>
  );
}
