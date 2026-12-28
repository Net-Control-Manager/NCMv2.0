import { useState } from 'react';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Panel } from '../../../components/Panel';
import { SecondFactorForm } from './SecondFactorForm';
import styles from './SecondFactorPanel.module.css';

export function SecondFactorPanel() {
  const [usesRecoveryCode, setUsesRecoveryCode] = useState(false);
  const method = usesRecoveryCode ? 'RECOVERY_CODE' : 'TOTP';

  return (
    <Panel title="Enter your code" description="This is the second step of your login.">
      <SecondFactorForm key={method} method={method} />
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
    </Panel>
  );
}
