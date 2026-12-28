import { useState } from 'react';
import { Button } from './Button';
import { ButtonRow } from './ButtonRow';
import styles from './SecondFactorChoice.module.css';
import { SecondFactorForm } from './SecondFactorForm';

/** Asks for a code from the authenticator app or, if the visitor prefers, a recovery code. */
export function SecondFactorChoice({ onAccepted }: { onAccepted?: () => void }) {
  const [usesRecoveryCode, setUsesRecoveryCode] = useState(false);
  const method = usesRecoveryCode ? 'RECOVERY_CODE' : 'TOTP';

  return (
    <>
      <SecondFactorForm key={method} method={method} onAccepted={onAccepted} />
      <div className={styles.otherMethod}>
        <ButtonRow>
          <Button
            variant="secondary"
            onClick={() => {
              setUsesRecoveryCode(!usesRecoveryCode);
            }}
          >
            {usesRecoveryCode ? 'Use your authenticator app' : 'Use a recovery code'}
          </Button>
        </ButtonRow>
      </div>
    </>
  );
}
