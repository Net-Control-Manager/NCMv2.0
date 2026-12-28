import type { ReactNode } from 'react';
import { ErrorMessage } from './ErrorMessage';
import styles from './PanelError.module.css';

/** An error between the centered texts and buttons of a panel or dialog, not in a form. */
export function PanelError({ children }: { children: ReactNode }) {
  return (
    <div className={styles.message}>
      <ErrorMessage>{children}</ErrorMessage>
    </div>
  );
}
