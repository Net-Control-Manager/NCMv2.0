import { useBands } from '../hooks/useBands';
import { MAX_FREQUENCIES } from '../lib/groupRules';
import { Button } from './Button';
import { FieldRows } from './FieldRows';
import { ProblemMessage } from './ProblemMessage';
import { SelectField } from './SelectField';
import { TextField } from './TextField';

const EMPTY_ROW = { bandId: '', frequency: '', backupFrequency: '' };

/** The `frequencies` of a form. A row that stays empty isn't saved. */
export function FrequencyRows() {
  const { data: bands, error, refetch } = useBands();
  const options = Object.fromEntries(bands?.map(({ id, name }) => [id, name]) ?? []);

  return (
    <>
      <FieldRows
        name="frequencies"
        title="Group frequencies (optional)"
        hint="The frequencies that the Group often uses, in your own words, such as 146.520 MHz."
        rowLabel="Frequency"
        addLabel="Add Frequency"
        emptyRow={EMPTY_ROW}
        maxRows={MAX_FREQUENCIES}
      >
        {(rowName) => (
          <>
            <SelectField
              name={`${rowName}.bandId`}
              label="Band"
              options={{ '': 'Choose a Band', ...options }}
            />
            <TextField name={`${rowName}.frequency`} label="Frequency" autoComplete="off" />
            <TextField
              name={`${rowName}.backupFrequency`}
              label="Backup (optional)"
              autoComplete="off"
            />
          </>
        )}
      </FieldRows>
      {!bands && error && (
        <div>
          <ProblemMessage error={error} />
          <Button variant="secondary" onClick={() => void refetch()}>
            Load the Bands again
          </Button>
        </div>
      )}
    </>
  );
}
