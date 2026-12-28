import type { ReactNode } from 'react';
import styles from './StatusMessage.module.css';

/**
 * Tells in a panel how things are, or that something was saved. A screen reader reads it out when
 * it changes, so render it also while it is empty.
 */
export function StatusMessage({ children }: { children: ReactNode }) {
  return (
    <p role="status" className={styles.status}>
      {children}
    </p>
  );
}
