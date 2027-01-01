import { createColumnHelper } from '@tanstack/react-table';
import type { ListedGroupResponse } from '../../api';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<typeof TABLE_FEATURES, ListedGroupResponse>();

export const LISTED_GROUP_COLUMNS = column.columns([
  column.accessor('name', { header: 'Group', meta: { isWide: true } }),
  column.accessor('callsign', { header: 'Callsign' }),
  column.accessor('groupType', { header: 'Group Type' }),
  column.accessor('activeManagerCount', {
    header: 'Active managers',
    cell: ({ getValue }) => getValue() || 'None',
  }),
  column.accessor('dateAdded', {
    header: 'Added',
    cell: ({ getValue }) => <DateTime value={getValue()} />,
  }),
  column.accessor('isDeleted', {
    header: 'Status',
    enableSorting: false,
    cell: ({ getValue }) => (getValue() ? 'Deleted' : 'Active'),
  }),
]);
