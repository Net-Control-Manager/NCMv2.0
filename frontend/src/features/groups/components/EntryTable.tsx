import type { ReactNode } from 'react';
import { CompleteListTable } from '../../../components/CompleteListTable';
import { ProblemMessage } from '../../../components/ProblemMessage';
import type { TableColumn } from '../../../lib/tableFeatures';

interface EntryTableProps<Entry extends { id: string }> {
  /** What kind of entry it is, such as "Roll Call". */
  kindName: string;
  /** The result of the query with all of them. */
  list: { data: Entry[] | undefined; error: unknown };
  /** One of them must have the ID `name`. */
  columns: TableColumn<Entry>[];
  rowActions?: (entry: Entry) => ReactNode;
}

/** The table of what a Group saves for its nets, by name, also while it isn't loaded. */
export function EntryTable<Entry extends { id: string }>({
  kindName,
  list: { data: entries, error },
  columns,
  rowActions,
}: EntryTableProps<Entry>) {
  if (!entries) return error ? <ProblemMessage error={error} /> : <p>Loading…</p>;
  return (
    <CompleteListTable
      label={`${kindName}s`}
      columns={columns}
      rows={entries}
      initialSort={{ id: 'name', desc: false }}
      emptyText={`There are no ${kindName}s yet.`}
      rowActions={rowActions}
    />
  );
}
