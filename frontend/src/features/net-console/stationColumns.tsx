import { createColumnHelper, sortFn_datetime } from '@tanstack/react-table';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';
import type { NetEntry } from './sampleNet';

const column = createColumnHelper<typeof TABLE_FEATURES, NetEntry>();

/** In the order of the design. On a phone each Station is a card of 2 to 3 lines. */
export const STATION_COLUMNS = column.columns([
  column.accessor('role', { header: 'Role', meta: { cardPlace: 'secondLine' } }),
  column.accessor('mode', { header: 'Mode', meta: { cardPlace: 'secondLine' } }),
  column.accessor('status', { header: 'Status', meta: { cardPlace: 'end' } }),
  column.accessor('traffic', { header: 'Traffic', meta: { cardPlace: 'secondLine' } }),
  column.accessor('callsign', { header: 'Callsign', meta: { cardPlace: 'title' } }),
  column.accessor('firstName', { header: 'First Name', meta: { cardPlace: 'beside' } }),
  column.accessor('lastName', { header: 'Last Name', meta: { cardPlace: 'rest' } }),
  column.accessor(({ timeIn }) => new Date(timeIn), {
    id: 'timeIn',
    header: 'Time IN',
    sortFn: sortFn_datetime,
    cell: ({ row }) => <DateTime value={row.original.timeIn} format="netTime" />,
    meta: { cardPlace: 'thirdLine', cardLabel: 'In' },
  }),
  column.accessor(({ timeOut }) => timeOut && new Date(timeOut), {
    id: 'timeOut',
    header: 'Time OUT',
    sortFn: sortFn_datetime,
    cell: ({ row: { original } }) =>
      original.timeOut && <DateTime value={original.timeOut} format="netTime" />,
    meta: { cardPlace: 'thirdLine', cardLabel: 'Out' },
  }),
]);
