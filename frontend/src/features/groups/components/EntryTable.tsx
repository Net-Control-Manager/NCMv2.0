import type { ColumnSort } from '@tanstack/react-table';
import type { ReactNode } from 'react';
import { CompleteListTable } from '../../../components/CompleteListTable';
import { ProblemMessage } from '../../../components/ProblemMessage';
import type { TableColumn } from '../../../lib/tableFeatures';

interface EntryTableProps<Entry extends { id: string }> {
  /** What kind of entry it is, such as "Roll Call". */
  kindName: string;
  /** The result of the query with all of them. */
  list: { data: Entry[] | undefined; error: unknown };
  columns: TableColumn<Entry>[];
  /** Without it, one of the columns must have the ID `name`. */
  initialSort?: ColumnSort;
  rowActions?: (entry: Entry) => ReactNode;
}

const BY_NAME = { id: 'name', desc: false };

/** The table of an `EntryList`, also while it isn't loaded. */
export function EntryTable<Entry extends { id: string }>({
  kindName,
  list: { data: entries, error },
  columns,
  initialSort = BY_NAME,
  rowActions,
}: EntryTableProps<Entry>) {
  if (!entries) return error ? <ProblemMessage error={error} /> : <p>Loading…</p>;
  return (
    <CompleteListTable
      label={`${kindName}s`}
      columns={columns}
      rows={entries}
      initialSort={initialSort}
      emptyText={`There are no ${kindName}s yet.`}
      rowActions={rowActions}
    />
  );
}
