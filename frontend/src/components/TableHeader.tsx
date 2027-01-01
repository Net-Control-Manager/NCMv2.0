import type { Header } from '@tanstack/react-table';
import type { TABLE_FEATURES } from '../lib/tableFeatures';
import styles from './TableHeader.module.css';

const DIRECTIONS = {
  asc: { ariaSort: 'ascending', arrow: '▲' },
  desc: { ariaSort: 'descending', arrow: '▼' },
} as const;

interface TableHeaderProps<Row extends object> {
  header: Header<typeof TABLE_FEATURES, Row>;
  /** For a table with many short columns. */
  isCompact?: boolean;
}

/** The title of a column. A button if the table can be sorted by it. */
export function TableHeader<Row extends object>({
  header: { column },
  isCompact,
}: TableHeaderProps<Row>) {
  const title = column.columnDef.header as string;
  const isSorted = column.getIsSorted();

  if (!column.getCanSort()) {
    return (
      <th
        role="columnheader"
        className={[styles.header, styles.unsorted, isCompact && styles.compact]
          .filter(Boolean)
          .join(' ')}
      >
        {title}
      </th>
    );
  }
  return (
    <th
      role="columnheader"
      className={styles.header}
      aria-sort={isSorted ? DIRECTIONS[isSorted].ariaSort : 'none'}
    >
      <button
        type="button"
        className={[styles.button, isCompact && styles.compact].filter(Boolean).join(' ')}
        onClick={() => {
          column.toggleSorting();
        }}
      >
        {title}{' '}
        <span aria-hidden="true" className={styles.arrow}>
          {isSorted && DIRECTIONS[isSorted].arrow}
        </span>
      </button>
    </th>
  );
}
