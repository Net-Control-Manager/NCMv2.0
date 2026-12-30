import { createColumnHelper } from '@tanstack/react-table';
import type { EmailLogSummaryResponse } from '../../api';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';
import { EMAIL_STATUSES } from './emailStatuses';

const column = createColumnHelper<typeof TABLE_FEATURES, EmailLogSummaryResponse>();

export const EMAIL_COLUMNS = column.columns([
  column.accessor('createdAt', {
    header: 'Time',
    cell: ({ getValue }) => <DateTime value={getValue()} />,
  }),
  column.accessor('status', {
    header: 'Status',
    cell: ({ getValue }) => EMAIL_STATUSES[getValue()],
  }),
  column.accessor('toAddresses', {
    header: 'To',
    enableSorting: false,
    cell: ({ getValue }) => getValue().join(', '),
  }),
  column.accessor('subject', { header: 'Subject', meta: { isWide: true } }),
  column.accessor('templateKey', { header: 'Template' }),
]);
