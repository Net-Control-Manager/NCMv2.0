import type { ReactNode } from 'react';
import styles from './FieldPairs.module.css';

/** Short fields of a form, two in a line where there is room. */
export function FieldPairs({ children }: { children: ReactNode }) {
  return <div className={styles.pairs}>{children}</div>;
}
