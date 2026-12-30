import { createColumnHelper } from '@tanstack/react-table';
import type { StationTokenResponse } from '../../api';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<typeof TABLE_FEATURES, StationTokenResponse>();

export const SIGN_IN_COLUMNS = column.columns([
  column.accessor('callsign', { header: 'Callsign' }),
  column.accessor('createdAt', {
    header: 'Signed in',
    cell: ({ getValue }) => <DateTime value={getValue()} />,
  }),
  column.accessor('lastUsedAt', {
    header: 'Last used',
    cell: ({ getValue }) => <DateTime value={getValue()} />,
  }),
]);
