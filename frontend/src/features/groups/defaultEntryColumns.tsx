import { createColumnHelper, sortFn_basic } from '@tanstack/react-table';
import type { DefaultEntryResponse } from '../../api';
import { Button } from '../../components/Button';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<typeof TABLE_FEATURES, DefaultEntryResponse>();

/** Keep the result: with new columns, the table would draw its cells anew and lose the focus. */
export const defaultEntryColumns = (onEdit: (entry: DefaultEntryResponse) => void) =>
  column.columns([
    column.accessor((_entry, index) => index + 1, {
      id: 'place',
      header: 'Place',
      sortFn: sortFn_basic,
    }),
    column.accessor('name', {
      header: 'Name',
      meta: { isWide: true },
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
  ]);
