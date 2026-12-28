import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { ProblemMessage } from '../../../components/ProblemMessage';

interface TwoFactorMethodsProps {
  onChooseTotp: () => void;
  onChooseEmail: () => void;
  onDecline: () => void;
  isSending: boolean;
  sendError: unknown;
}

export function TwoFactorMethods({
  onChooseTotp,
  onChooseEmail,
  onDecline,
  isSending,
  sendError,
}: TwoFactorMethodsProps) {
  return (
    <>
      {!!sendError && <ProblemMessage error={sendError} />}
      <ButtonRow>
        <Button onClick={onChooseTotp}>Use an authenticator app</Button>
        <Button onClick={onChooseEmail} disabled={isSending}>
          Get codes by email
        </Button>
        <Button variant="secondary" onClick={onDecline}>
          Not now
        </Button>
      </ButtonRow>
    </>
  );
}
