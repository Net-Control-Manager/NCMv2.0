import type { Table } from '@tanstack/react-table';
import type { ReactNode } from 'react';
import type { FieldValues } from 'react-hook-form';
import type { RowEditor } from '../hooks/useRowEditor';
import type { TABLE_FEATURES } from '../lib/tableFeatures';
import styles from './SortableTable.module.css';
import { TableHeader } from './TableHeader';
import { TableRow } from './TableRow';

interface SortableTableProps<Row extends object, Values extends FieldValues> {
  /** What the rows are, for example "Admins". */
  label: string;
  table: Table<typeof TABLE_FEATURES, Row>;
  /** On a phone each row is a card of a few lines. The columns say where on it they stand. */
  hasCards?: boolean;
  /** The buttons at the end of a row. */
  rowActions?: (row: Row) => ReactNode;
  rowEditor?: RowEditor<Values>;
}

/** What `ListTable` and `CompleteListTable` show. Use one of them, never this by itself. */
export function SortableTable<Row extends object, Values extends FieldValues>({
  label,
  table,
  hasCards,
  rowActions,
  rowEditor,
}: SortableTableProps<Row, Values>) {
  const headers = table.getHeaderGroups().flatMap((group) => group.headers);

  return (
    // The roles look needless, but on a phone the CSS makes these elements lose them.
    <table role="table" aria-label={label} className={styles.table}>
      <thead role="rowgroup" className={styles.head}>
        <tr role="row" className={styles.headRow}>
          {headers.map((header) => (
            <TableHeader key={header.id} header={header} isCompact={hasCards} />
          ))}
          {rowActions && (
            <th role="columnheader" className={styles.actionsHeader}>
              Actions
            </th>
          )}
        </tr>
      </thead>
      <tbody role="rowgroup" className={styles.body}>
        {table.getRowModel().rows.map((row) => (
          <TableRow
            key={row.id}
            row={row}
            isCard={hasCards}
            actions={rowActions?.(row.original)}
            editor={rowEditor?.rowId === row.id ? rowEditor : undefined}
          />
        ))}
      </tbody>
    </table>
  );
}
