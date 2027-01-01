import { useFieldArray, useFormContext } from 'react-hook-form';
import { useBands } from '../hooks/useBands';
import { EMPTY_FREQUENCY, MAX_FREQUENCIES, type NewGroup } from '../lib/groupRules';
import { ChoicesProblem } from './ChoicesProblem';
import { FieldRows } from './FieldRows';
import { FrequencyFields } from './FrequencyFields';

/** The `frequencies` of a form. A row that stays empty isn't saved. */
export function FrequencyRows() {
  const bands = useBands();
  const { control } = useFormContext<NewGroup>();
  const { fields, append, remove } = useFieldArray({ control, name: 'frequencies' });

  return (
    <>
      <FieldRows
        name="frequencies"
        rows={{ fields, remove }}
        onAdd={() => {
          append(EMPTY_FREQUENCY);
        }}
        title="Group frequencies (optional)"
        hint="The frequencies that the Group often uses, in your own words, such as 146.520 MHz."
        rowLabel="Frequency"
        addLabel="Add Frequency"
        maxRows={MAX_FREQUENCIES}
      >
        {(rowName) => <FrequencyFields namePrefix={`${rowName}.`} bands={bands.data ?? []} />}
      </FieldRows>
      <ChoicesProblem choices={bands} name="Bands" />
    </>
  );
}
