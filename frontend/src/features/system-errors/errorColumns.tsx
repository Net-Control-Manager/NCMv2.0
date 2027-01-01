import { createColumnHelper } from '@tanstack/react-table';
import type { SystemErrorSummaryResponse } from '../../api';
import { DateTime } from '../../components/DateTime';
import { ERROR_KINDS } from '../../lib/errorKinds';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<typeof TABLE_FEATURES, SystemErrorSummaryResponse>();

export const ERROR_COLUMNS = column.columns([
  column.accessor('lastAt', {
    header: 'Last time',
    cell: ({ getValue }) => <DateTime value={getValue()} />,
  }),
  column.accessor('kind', { header: 'Error', cell: ({ getValue }) => ERROR_KINDS[getValue()] }),
  column.accessor('subject', { header: 'Where', meta: { isWide: true } }),
  column.accessor('occurrences', { header: 'Times' }),
  column.accessor('isSolved', {
    header: 'Status',
    enableSorting: false,
    cell: ({ getValue }) => (getValue() ? 'Solved' : 'Open'),
  }),
]);
