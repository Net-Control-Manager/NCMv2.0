import { FlexRender, type Row } from '@tanstack/react-table';
import { useId } from 'react';
import { type FieldValues, FormProvider } from 'react-hook-form';
import type { RowEditor } from '../hooks/useRowEditor';
import { submitForm } from '../lib/submitForm';
import type { TABLE_FEATURES } from '../lib/tableFeatures';
import { Button } from './Button';
import { ErrorMessage } from './ErrorMessage';
import { TableCell } from './TableCell';
import styles from './TableRow.module.css';

interface EditedTableRowProps<Item extends object, Values extends FieldValues> {
  row: Row<typeof TABLE_FEATURES, Item>;
  editor: RowEditor<Values>;
}

/** HTML allows no form around a row, so the form is in the last cell, and the fields name it. */
export function EditedTableRow<Item extends object, Values extends FieldValues>({
  row,
  editor: { form, onSave, onCancel },
}: EditedTableRowProps<Item, Values>) {
  const formId = useId();
  const { errors, isSubmitting } = form.formState;
  const submit = submitForm(form, onSave);

  return (
    <FormProvider {...form}>
      <tr role="row" className={styles.row}>
        {row.getAllCells().map((cell) => {
          const { header, meta } = cell.column.columnDef;
          return (
            <TableCell key={cell.id} label={header as string} isWide={meta?.isWide}>
              {meta?.editField ? meta.editField(formId) : <FlexRender cell={cell} />}
            </TableCell>
          );
        })}
        <TableCell>
          <form
            id={formId}
            noValidate
            className={styles.actions}
            onSubmit={(event) => void submit(event)}
          >
            <Button type="submit" disabled={isSubmitting}>
              Save
            </Button>
            <Button variant="secondary" disabled={isSubmitting} onClick={onCancel}>
              Cancel
            </Button>
            {errors.root && <ErrorMessage>{errors.root.message}</ErrorMessage>}
          </form>
        </TableCell>
      </tr>
    </FormProvider>
  );
}
