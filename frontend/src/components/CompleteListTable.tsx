import { type ColumnSort, sortFn_text, useTable } from '@tanstack/react-table';
import type { ReactNode } from 'react';
import { TABLE_FEATURES, type TableColumn } from '../lib/tableFeatures';
import styles from './CompleteListTable.module.css';
import { SortableTable } from './SortableTable';
import { StatusMessage } from './StatusMessage';

interface CompleteListTableProps<Row extends { id: string | number }> {
  /** What the rows are, for example "Active Stations". */
  label: string;
  columns: TableColumn<Row>[];
  /** All of them, not only one page. */
  rows: Row[];
  initialSort: ColumnSort;
  /** Shown if there are no rows. */
  emptyText: string;
  hasCards?: boolean;
  /** The buttons at the end of a row. */
  rowActions?: (row: Row) => ReactNode;
}

/**
 * The table of a short list that the browser has completely, such as the Stations of a net. It
 * sorts without asking the server (decision 0005). Longer lists need `ListTable`.
 */
export function CompleteListTable<Row extends { id: string | number }>({
  label,
  columns,
  rows,
  initialSort,
  emptyText,
  hasCards,
  rowActions,
}: CompleteListTableProps<Row>) {
  const table = useTable({
    features: TABLE_FEATURES,
    columns,
    data: rows,
    // A missing value stands last in both directions.
    defaultColumn: { sortFn: sortFn_text, sortUndefined: 'last' },
    getRowId: (row) => String(row.id),
    enableSortingRemoval: false,
    enableMultiSort: false,
    sortDescFirst: false,
    initialState: { sorting: [initialSort] },
  });

  return (
    <div className={styles.list}>
      <StatusMessage>{rows.length === 0 && emptyText}</StatusMessage>
      <SortableTable label={label} table={table} hasCards={hasCards} rowActions={rowActions} />
    </div>
  );
}
