import type { LoginProof } from '../hooks/useRecentLogin';
import { Dialog } from './Dialog';
import { RecentPasswordForm } from './RecentPasswordForm';
import { SecondFactorChoice } from './SecondFactorChoice';

const DESCRIPTIONS = {
  CODE: 'Your last code is more than 10 minutes old. NCM finishes your change as soon as you enter a new one.',
  PASSWORD:
    'You entered your password more than 10 minutes ago. NCM finishes your change as soon as you enter it again.',
};

interface RecentLoginDialogProps {
  /** Undefined while nothing is asked. */
  requestedProof: LoginProof | undefined;
  onAnswer: (isGiven: boolean) => void;
}

/** Render it outside any form: React would also send that form when this dialog's form is sent. */
export function RecentLoginDialog({ requestedProof, onAnswer }: RecentLoginDialogProps) {
  function accept() {
    onAnswer(true);
  }

  if (!requestedProof) return null;
  return (
    <Dialog
      title="Confirm it's you"
      description={DESCRIPTIONS[requestedProof]}
      isOpen
      onClose={() => {
        onAnswer(false);
      }}
    >
      {requestedProof === 'CODE' ? (
        <SecondFactorChoice onAccepted={accept} />
      ) : (
        <RecentPasswordForm onAccepted={accept} />
      )}
    </Dialog>
  );
}
