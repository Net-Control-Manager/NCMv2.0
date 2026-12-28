import { useSecondFactorChoice } from '../hooks/useSecondFactorChoice';
import { Button } from './Button';
import { OtherActions } from './OtherActions';
import { ProblemMessage } from './ProblemMessage';
import { SecondFactorForm } from './SecondFactorForm';

const CHOICES = {
  TOTP: 'Use your authenticator app',
  RECOVERY_CODE: 'Use a recovery code',
  EMAIL: 'Email me a code',
};

/** Asks for a code, by any of the methods that this account has. */
export function SecondFactorChoice({ onAccepted }: { onAccepted?: () => void }) {
  const { methods, method, chooseMethod, isSending, sendError, sentCodes } =
    useSecondFactorChoice();

  return (
    <>
      {method && (
        <SecondFactorForm
          key={`${method} ${sentCodes.toString()}`}
          method={method}
          onAccepted={onAccepted}
        />
      )}
      {sendError && <ProblemMessage error={sendError} />}
      <OtherActions>
        {methods
          .filter((choice) => choice !== method || choice === 'EMAIL')
          .map((choice) => (
            <Button
              key={choice}
              variant={method ? 'secondary' : 'primary'}
              disabled={isSending}
              onClick={() => {
                chooseMethod(choice);
              }}
            >
              {choice === method ? 'Send a new code' : CHOICES[choice]}
            </Button>
          ))}
      </OtherActions>
    </>
  );
}
