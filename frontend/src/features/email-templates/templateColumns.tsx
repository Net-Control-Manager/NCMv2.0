import { createColumnHelper } from '@tanstack/react-table';
import type { EmailTemplateSummaryResponse } from '../../api';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<
  typeof TABLE_FEATURES,
  EmailTemplateSummaryResponse & { id: string }
>();

export const TEMPLATE_COLUMNS = column.columns([
  column.accessor('templateKey', { header: 'Template' }),
  column.accessor('description', {
    header: 'Description',
    enableSorting: false,
    meta: { isWide: true },
  }),
  column.accessor('updatedAt', {
    header: 'Last change',
    cell: ({ getValue }) => <DateTime value={getValue()} />,
  }),
]);
