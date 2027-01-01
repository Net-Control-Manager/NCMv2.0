import type { ReactNode } from 'react';
import { ButtonRow } from '../../../components/ButtonRow';
import { ProblemMessage } from '../../../components/ProblemMessage';
import styles from './PanelItem.module.css';

interface PanelItemProps {
  title: string;
  explanation: string;
  /** Why the last change couldn't start or failed. */
  error: unknown;
  /** The buttons that change it. */
  children: ReactNode;
}

/** One of several things in a panel, such as a 2FA method or a Station. */
export function PanelItem({ title, explanation, error, children }: PanelItemProps) {
  return (
    <div className={styles.item}>
      <h3 className={styles.title}>{title}</h3>
      <p className={styles.explanation}>{explanation}</p>
      {!!error && <ProblemMessage error={error} />}
      <ButtonRow>{children}</ButtonRow>
    </div>
  );
}
