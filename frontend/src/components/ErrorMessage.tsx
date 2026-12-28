import type { ReactNode } from 'react';
import styles from './ErrorMessage.module.css';

/** Read out at once by a screen reader. */
export function ErrorMessage({ children }: { children: ReactNode }) {
  return (
    <p role="alert" className={styles.error}>
      {children}
    </p>
  );
}
