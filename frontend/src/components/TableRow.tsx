import { FlexRender, type Row } from '@tanstack/react-table';
import type { ReactNode } from 'react';
import type { FieldValues } from 'react-hook-form';
import { useFocusAfterEditing } from '../hooks/useFocusAfterEditing';
import type { RowEditor } from '../hooks/useRowEditor';
import type { TABLE_FEATURES } from '../lib/tableFeatures';
import { EditedTableRow } from './EditedTableRow';
import { TableCell } from './TableCell';
import styles from './TableRow.module.css';

interface TableRowProps<Item extends object, Values extends FieldValues> {
  row: Row<typeof TABLE_FEATURES, Item>;
  /** Whether the row is a card on a phone. */
  isCard?: boolean;
  /** Undefined if the table has no actions. */
  actions: ReactNode;
  /** Only while this row is edited. */
  editor: RowEditor<Values> | undefined;
}

export function TableRow<Item extends object, Values extends FieldValues>({
  row,
  isCard,
  actions,
  editor,
}: TableRowProps<Item, Values>) {
  const rowRef = useFocusAfterEditing(!!editor);

  if (editor) return <EditedTableRow row={row} editor={editor} />;
  return (
    <tr ref={rowRef} role="row" className={isCard ? styles.card : styles.row}>
      {row.getAllCells().map((cell) => {
        const { header, meta } = cell.column.columnDef;
        const isMissing = cell.getValue() == null;
        return (
          <TableCell
            key={cell.id}
            label={isCard ? !isMissing && meta?.cardLabel : (header as string)}
            cardPlace={isCard ? meta?.cardPlace : undefined}
            isMissing={isMissing}
            isWide={meta?.isWide}
          >
            <FlexRender cell={cell} />
          </TableCell>
        );
      })}
      {actions !== undefined && (
        <TableCell>
          <div className={styles.actions}>{actions}</div>
        </TableCell>
      )}
    </tr>
  );
}
