import type { ReactNode } from 'react';
import styles from './ButtonRow.module.css';

/** Buttons outside a form, side by side and centered like the headings above them. */
export function ButtonRow({ children }: { children: ReactNode }) {
  return <div className={styles.row}>{children}</div>;
}
