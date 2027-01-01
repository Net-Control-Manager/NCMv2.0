import type { ReactNode } from 'react';
import type { ColumnMeta } from '../lib/tableFeatures';
import styles from './TableCell.module.css';

interface TableCellProps {
  /** The title of the column. On a phone it stands in front of the content. */
  label?: string | false;
  isWide?: boolean;
  /** Only in a row that is a card on a phone. */
  cardPlace?: ColumnMeta['cardPlace'];
  /** There is no value, so a card shows no dot for it. */
  isMissing?: boolean;
  children: ReactNode;
}

export function TableCell({ label, isWide, cardPlace, isMissing, children }: TableCellProps) {
  const cellStyles = cardPlace
    ? [styles.cell, styles.onCard, styles[cardPlace], isMissing && styles.missing]
        .filter(Boolean)
        .join(' ')
    : styles.cell;

  return (
    <td role="cell" className={cellStyles}>
      {label && (
        <span aria-hidden="true" className={styles.label}>
          {label}
        </span>
      )}
      <div className={isWide ? styles.wideContent : styles.content}>{children}</div>
    </td>
  );
}
