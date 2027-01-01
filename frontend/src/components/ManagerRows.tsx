import { MAX_NEW_MANAGERS } from '../lib/groupRules';
import { FieldRows } from './FieldRows';
import { ManagerField } from './ManagerField';

const EMPTY_ROW = { contact: '' };

/** The `managers` of a form: callsigns and email addresses. */
export function ManagerRows() {
  return (
    <FieldRows
      name="managers"
      title="More managers (optional)"
      hint="Managers have the same rights as you. Someone added by callsign is a manager at once. An email address gets an invitation that lasts 7 days."
      rowLabel="Manager"
      addLabel="Add Manager"
      emptyRow={EMPTY_ROW}
      maxRows={MAX_NEW_MANAGERS}
    >
      {(rowName) => <ManagerField name={`${rowName}.contact`} />}
    </FieldRows>
  );
}
