import type { ReactNode } from 'react';
import { ButtonRow } from '../../../components/ButtonRow';
import { ProblemMessage } from '../../../components/ProblemMessage';
import styles from './TwoFactorMethod.module.css';

interface TwoFactorMethodProps {
  name: string;
  isOn: boolean;
  explanation: string;
  /** Why turning it on couldn't start. */
  error: unknown;
  /** The buttons that change it. */
  children: ReactNode;
}

export function TwoFactorMethod({
  name,
  isOn,
  explanation,
  error,
  children,
}: TwoFactorMethodProps) {
  return (
    <div className={styles.method}>
      <h3 className={styles.name}>
        {name}: {isOn ? 'on' : 'off'}
      </h3>
      <p className={styles.explanation}>{explanation}</p>
      {!!error && <ProblemMessage error={error} />}
      <ButtonRow>{children}</ButtonRow>
    </div>
  );
}
