import { useFieldArray, useFormContext } from 'react-hook-form';
import { MAX_NEW_MANAGERS, type NewGroup } from '../lib/groupRules';
import { FieldRows } from './FieldRows';
import { ManagerField } from './ManagerField';

/** The `managers` of a form: callsigns and email addresses. */
export function ManagerRows() {
  const { control } = useFormContext<NewGroup>();
  const { fields, append, remove } = useFieldArray({ control, name: 'managers' });

  return (
    <FieldRows
      name="managers"
      rows={{ fields, remove }}
      onAdd={() => {
        append({ contact: '' });
      }}
      title="More managers (optional)"
      hint="Managers have the same rights as you. Someone added by callsign is a manager at once. An email address gets an invitation that lasts 7 days."
      rowLabel="Manager"
      addLabel="Add Manager"
      maxRows={MAX_NEW_MANAGERS}
    >
      {(rowName) => <ManagerField name={`${rowName}.contact`} />}
    </FieldRows>
  );
}
