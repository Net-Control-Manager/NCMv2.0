import { useState } from 'react';
import type { DefaultValues, FieldValues } from 'react-hook-form';
import type { z } from 'zod';
import { useSchemaForm } from './useSchemaForm';

/**
 * Edits one row of a `ListTable` in place. The typed values are kept here, so a newly loaded list
 * doesn't replace them.
 *
 * @param save returns nothing if the visitor changed their mind; then the row stays open
 */
export function useRowEditor<Values extends FieldValues>(
  schema: z.ZodType<Values, Values>,
  save: (rowId: string, values: Values) => Promise<object | undefined>,
) {
  const [rowId, setRowId] = useState<string>();
  const form = useSchemaForm(schema, {} as DefaultValues<Values>);

  function stopEditing() {
    setRowId(undefined);
  }

  return {
    startEditing: (id: string, values: Values) => {
      form.reset(values);
      setRowId(id);
    },
    rowEditor: {
      rowId,
      form,
      onSave: async (values: Values) => {
        if (rowId && (await save(rowId, values))) stopEditing();
      },
      onCancel: stopEditing,
    },
  };
}

export type RowEditor<Values extends FieldValues> = ReturnType<
  typeof useRowEditor<Values>
>['rowEditor'];
