import { createColumnHelper, sortFn_datetime } from '@tanstack/react-table';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';
import type { NetTimelineEntry } from './sampleNet';

const column = createColumnHelper<typeof TABLE_FEATURES, NetTimelineEntry>();

/** Only the time can be sorted: the Timeline tells what happened one after the other. */
export const TIMELINE_COLUMNS = column.columns([
  column.accessor(({ enteredAt }) => new Date(enteredAt), {
    id: 'enteredAt',
    header: 'Date/Time',
    sortFn: sortFn_datetime,
    cell: ({ row }) => <DateTime value={row.original.enteredAt} format="net" />,
    meta: { cardPlace: 'title' },
  }),
  column.accessor('actorCallsign', {
    header: 'Actor',
    enableSorting: false,
    meta: { cardPlace: 'secondLine', cardLabel: 'Actor' },
  }),
  column.accessor('stationCallsign', {
    header: 'Station Updated',
    enableSorting: false,
    meta: { cardPlace: 'secondLine', cardLabel: 'Station' },
  }),
  column.accessor('remarks', {
    header: 'Remarks',
    enableSorting: false,
    meta: { cardPlace: 'thirdLine', isWide: true },
  }),
]);
