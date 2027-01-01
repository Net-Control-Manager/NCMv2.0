import type { ReactNode } from 'react';
import styles from './RowList.module.css';

interface RowListProps {
  /** What the list is, for screen readers. */
  label: string;
  children: ReactNode;
}

/** A short list on the page of a Group. Its children are `RowListItem`s. */
export function RowList({ label, children }: RowListProps) {
  return (
    <ol aria-label={label} className={styles.rows}>
      {children}
    </ol>
  );
}
