import type { ReactNode } from 'react';
import { ButtonRow } from './ButtonRow';
import styles from './OtherActions.module.css';

/** What someone can do instead of filling in the form above. */
export function OtherActions({ children }: { children: ReactNode }) {
  return (
    <div className={styles.actions}>
      <ButtonRow>{children}</ButtonRow>
    </div>
  );
}
