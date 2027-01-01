import { createColumnHelper, sortFn_datetime } from '@tanstack/react-table';
import type { GroupTextResponse } from '../../api';
import { Button } from '../../components/Button';
import { DateTime } from '../../components/DateTime';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<typeof TABLE_FEATURES, GroupTextResponse>();

/** Keep the result: with new columns, the table would draw its cells anew and lose the focus. */
const columnsWith = (header: string) => (onEdit: (text: GroupTextResponse) => void) =>
  column.columns([
    column.accessor('name', {
      header,
      cell: ({ row: { original } }) => (
        <Button
          variant="link"
          onClick={() => {
            onEdit(original);
          }}
        >
          {original.name}
        </Button>
      ),
    }),
    column.accessor('dateAdded', {
      header: 'Added',
      sortFn: sortFn_datetime,
      cell: ({ getValue }) => <DateTime value={getValue()} />,
    }),
  ]);

export const preambleColumns = columnsWith('Preamble');
export const closingColumns = columnsWith('Closing');
