import { useTurnOffTwoFactor } from '../hooks/useTurnOffTwoFactor';
import { SensitiveActionDialog } from '../../../components/SensitiveActionDialog';

const TEXTS = {
  TOTP: {
    title: 'Turn off your authenticator app?',
    result: 'Its codes and your recovery codes stop working.',
    otherMethod: 'You still need a code by email at each login.',
  },
  EMAIL: {
    title: 'Turn off codes by email?',
    result: 'You no longer get codes by email.',
    otherMethod: 'You still need a code from your authenticator app at each login.',
  },
};

interface TurnOffMethodDialogProps {
  method: keyof typeof TEXTS;
  /** Whether the account has no other 2FA method. */
  isOnlyMethod: boolean;
  isOpen: boolean;
  onClose: () => void;
}

export function TurnOffMethodDialog({
  method,
  isOnlyMethod,
  isOpen,
  onClose,
}: TurnOffMethodDialogProps) {
  const { title, result, otherMethod } = TEXTS[method];
  const consequence = isOnlyMethod
    ? 'After that, your password alone is enough to log in.'
    : otherMethod;

  return (
    <SensitiveActionDialog
      title={title}
      description={`${result} ${consequence}`}
      confirmLabel="Turn off"
      action={useTurnOffTwoFactor(method)}
      isOpen={isOpen}
      onClose={onClose}
    />
  );
}
