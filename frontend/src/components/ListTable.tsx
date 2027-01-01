import { useTable } from '@tanstack/react-table';
import type { ReactNode } from 'react';
import type { FieldValues } from 'react-hook-form';
import type { PageMetadata } from '../api';
import type { RowEditor } from '../hooks/useRowEditor';
import type { useTableState } from '../hooks/useTableState';
import { TABLE_FEATURES, type TableColumn } from '../lib/tableFeatures';
import { ErrorMessage } from './ErrorMessage';
import styles from './ListTable.module.css';
import { TableHeader } from './TableHeader';
import { TablePager } from './TablePager';
import { TableRow } from './TableRow';

interface ListTableProps<Row extends { id: string | number }, Values extends FieldValues> {
  /** What the rows are, for example "Admins". */
  label: string;
  columns: TableColumn<Row>[];
  /** The query for the page that `tableState` asks for. */
  list: { data?: { content: Row[]; page: PageMetadata }; isError: boolean };
  tableState: ReturnType<typeof useTableState<object>>;
  /** The search, the filters, and buttons for the whole list. */
  controls?: ReactNode;
  /** The buttons at the end of a row. */
  rowActions?: (row: Row) => ReactNode;
  rowEditor?: RowEditor<Values>;
}

const NO_ROWS: never[] = [];

/**
 * The table of every list in the admin portal (spec A2.7 AC2, decision 0004). The API sorts,
 * filters and pages.
 */
export function ListTable<
  Row extends { id: string | number },
  Values extends FieldValues = FieldValues,
>({
  label,
  columns,
  list: { data, isError },
  tableState,
  controls,
  rowActions,
  rowEditor,
}: ListTableProps<Row, Values>) {
  const sorting = [tableState.sort];
  const table = useTable({
    features: TABLE_FEATURES,
    columns,
    data: data?.content ?? NO_ROWS,
    getRowId: (row) => String(row.id),
    manualSorting: true,
    enableSortingRemoval: false,
    enableMultiSort: false,
    sortDescFirst: false,
    state: { sorting },
    onSortingChange: (update) => {
      const [newSort] = typeof update === 'function' ? update(sorting) : update;
      if (newSort) tableState.changeSort(newSort);
    },
  });
  const headers = table.getHeaderGroups().flatMap((group) => group.headers);

  return (
    <div className={styles.list}>
      {controls && <div className={styles.controls}>{controls}</div>}
      {isError && <ErrorMessage>The list could not be loaded.</ErrorMessage>}
      {/* The roles look needless, but on a phone the CSS makes these elements lose them. */}
      <table role="table" aria-label={label} className={styles.table}>
        <thead role="rowgroup" className={styles.head}>
          <tr role="row" className={styles.headRow}>
            {headers.map((header) => (
              <TableHeader key={header.id} header={header} />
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
              actions={rowActions?.(row.original)}
              editor={rowEditor?.rowId === row.id ? rowEditor : undefined}
            />
          ))}
        </tbody>
      </table>
      <TablePager page={data?.page} isLoading={!data && !isError} onChange={tableState.setPage} />
    </div>
  );
}
