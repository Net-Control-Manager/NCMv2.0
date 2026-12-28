import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { ProblemMessage } from '../../../components/ProblemMessage';

interface TwoFactorMethodsProps {
  onChooseTotp: () => void;
  onChooseEmail: () => void;
  onDecline: () => void;
  /** While the chosen method is made ready, such as by sending a code. */
  isStarting: boolean;
  startError: unknown;
}

export function TwoFactorMethods({
  onChooseTotp,
  onChooseEmail,
  onDecline,
  isStarting,
  startError,
}: TwoFactorMethodsProps) {
  return (
    <>
      {!!startError && <ProblemMessage error={startError} />}
      <ButtonRow>
        <Button onClick={onChooseTotp} disabled={isStarting}>
          Use an authenticator app
        </Button>
        <Button onClick={onChooseEmail} disabled={isStarting}>
          Get codes by email
        </Button>
        <Button variant="secondary" onClick={onDecline}>
          Not now
        </Button>
      </ButtonRow>
    </>
  );
}
