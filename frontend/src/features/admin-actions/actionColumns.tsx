import { createColumnHelper } from '@tanstack/react-table';
import type { AdminActionResponse } from '../../api';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<typeof TABLE_FEATURES, AdminActionResponse>();

export const ACTION_COLUMNS = column.columns([
  column.accessor('happenedAt', {
    header: 'Time',
    cell: ({ getValue }) => <DateTime value={getValue()} />,
  }),
  column.accessor('admin', { header: 'Admin', enableSorting: false, meta: { isWide: true } }),
  column.accessor('action', { header: 'Action', enableSorting: false }),
  column.accessor('subject', { header: 'Changed', enableSorting: false, meta: { isWide: true } }),
  column.accessor('detail', { header: 'Details', enableSorting: false }),
]);
