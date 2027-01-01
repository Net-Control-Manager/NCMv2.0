import { createColumnHelper } from '@tanstack/react-table';
import type { UserResponse } from '../../api';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';
import { describeTwoFactor, describeUserStatus } from './userTexts';

const column = createColumnHelper<typeof TABLE_FEATURES, UserResponse>();

export const USER_COLUMNS = column.columns([
  column.accessor('email', { header: 'Email address', meta: { isWide: true } }),
  column.accessor('phoneNumber', { header: 'Phone number', enableSorting: false }),
  column.accessor('stations', {
    header: 'Stations',
    enableSorting: false,
    cell: ({ getValue }) =>
      getValue()
        .map(({ callsign }) => callsign)
        .join(', ') || 'None',
  }),
  column.display({
    id: 'twoFactor',
    header: '2FA',
    cell: ({ row }) => describeTwoFactor(row.original),
  }),
  column.display({
    id: 'status',
    header: 'Status',
    cell: ({ row }) => describeUserStatus(row.original),
  }),
]);
