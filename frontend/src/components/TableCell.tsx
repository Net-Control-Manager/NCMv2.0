import type { ReactNode } from 'react';
import styles from './TableCell.module.css';

interface TableCellProps {
  /** The title of the column. On a phone it stands in front of the content. */
  label?: string;
  isWide?: boolean;
  children: ReactNode;
}

export function TableCell({ label, isWide, children }: TableCellProps) {
  return (
    <td role="cell" className={styles.cell}>
      {label && (
        <span aria-hidden="true" className={styles.label}>
          {label}
        </span>
      )}
      <div className={isWide ? styles.wideContent : styles.content}>{children}</div>
    </td>
  );
}
