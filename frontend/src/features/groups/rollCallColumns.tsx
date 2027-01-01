import { createColumnHelper, sortFn_basic } from '@tanstack/react-table';
import type { RollCallResponse } from '../../api';
import { Button } from '../../components/Button';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<typeof TABLE_FEATURES, RollCallResponse>();

/** Keep the result: with new columns, the table would draw its cells anew and lose the focus. */
export const rollCallColumns = (onEdit: (rollCall: RollCallResponse) => void) =>
  column.columns([
    column.accessor('name', {
      header: 'Roll Call',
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
    column.accessor(({ callsigns }) => callsigns.length, {
      id: 'callsigns',
      header: 'Callsigns',
      sortFn: sortFn_basic,
    }),
  ]);
