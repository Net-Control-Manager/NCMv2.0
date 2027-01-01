import {
  type ColumnDef,
  createSortedRowModel,
  metaHelper,
  rowSortingFeature,
  tableFeatures,
} from '@tanstack/react-table';
import type { ReactNode } from 'react';

export interface ColumnMeta {
  /**
   * What the cell shows while its row is edited: a `TextField` with this `form` and a hidden label.
   * Without it, the cell stays as it is.
   */
  editField?: (formId: string) => ReactNode;
  /** For a column with long text. */
  isWide?: boolean;
  /**
   * Where the value stands on the card of its row, in a table that shows cards on a phone:
   * the first line has a title, a text beside it, one that takes the rest, and one at the end.
   * A title never wraps, so it must be short.
   */
  cardPlace?: 'title' | 'beside' | 'rest' | 'end' | 'secondLine' | 'thirdLine';
  /** A short name in front of the value on the card. Screen readers read the column's title. */
  cardLabel?: string;
}

/** What our tables use of TanStack Table. Only `CompleteListTable` sorts here (decision 0005). */
export const TABLE_FEATURES = tableFeatures({
  rowSortingFeature,
  sortedRowModel: createSortedRowModel(),
  columnMeta: metaHelper<ColumnMeta>(),
});

/** In a `ListTable`, the ID of a column is the name that the API sorts by. */
export type TableColumn<Row extends object> = ColumnDef<typeof TABLE_FEATURES, Row>;
