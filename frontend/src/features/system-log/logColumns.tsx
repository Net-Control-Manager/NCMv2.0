import { createColumnHelper } from '@tanstack/react-table';
import type { SystemLogSummaryResponse } from '../../api';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';
import { LOG_LEVELS } from './logLevels';

const column = createColumnHelper<typeof TABLE_FEATURES, SystemLogSummaryResponse>();

export const LOG_COLUMNS = column.columns([
  column.accessor('loggedAt', {
    header: 'Time',
    cell: ({ getValue }) => <DateTime value={getValue()} />,
  }),
  column.accessor('level', {
    header: 'Level',
    cell: ({ getValue }) => LOG_LEVELS[getValue()],
  }),
  column.accessor('source', {
    header: 'Source',
    // The full name of a class is long. The opened line shows it.
    cell: ({ getValue }) => getValue().split('.').at(-1),
  }),
  column.accessor('firstLine', { header: 'Text', enableSorting: false, meta: { isWide: true } }),
]);
