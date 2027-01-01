import type { ReactNode } from 'react';
import styles from './HiddenText.module.css';

/** Text for screen readers only, where the design has just an icon or a placeholder. */
export function HiddenText({ children }: { children: ReactNode }) {
  return <span className={styles.hidden}>{children}</span>;
}
