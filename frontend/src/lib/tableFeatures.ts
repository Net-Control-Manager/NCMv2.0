import {
  type ColumnDef,
  metaHelper,
  rowSortingFeature,
  tableFeatures,
} from '@tanstack/react-table';
import type { ReactNode } from 'react';

interface ColumnMeta {
  /**
   * What the cell shows while its row is edited: a `TextField` with this `form` and a hidden label.
   * Without it, the cell stays as it is.
   */
  editField?: (formId: string) => ReactNode;
  /** For a column with long text. */
  isWide?: boolean;
}

/** What `ListTable` uses of TanStack Table. The API does the rest (decision 0004). */
export const TABLE_FEATURES = tableFeatures({
  rowSortingFeature,
  columnMeta: metaHelper<ColumnMeta>(),
});

/** The ID of a column is the name that the API sorts by. */
export type TableColumn<Row extends object> = ColumnDef<typeof TABLE_FEATURES, Row>;
