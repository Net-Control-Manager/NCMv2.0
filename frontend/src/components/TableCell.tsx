import type { ReactNode } from 'react';
import styles from './TableCell.module.css';

interface TableCellProps {
  /** The title of the column. On a phone it stands in front of the content. */
  label?: string;
  children: ReactNode;
}

export function TableCell({ label, children }: TableCellProps) {
  return (
    <td role="cell" className={styles.cell}>
      {label && (
        <span aria-hidden="true" className={styles.label}>
          {label}
        </span>
      )}
      <div className={styles.content}>{children}</div>
    </td>
  );
}
