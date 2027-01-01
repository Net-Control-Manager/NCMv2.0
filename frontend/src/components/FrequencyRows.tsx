import { useBands } from '../hooks/useBands';
import { EMPTY_FREQUENCY, MAX_FREQUENCIES } from '../lib/groupRules';
import { BandsProblem } from './BandsProblem';
import { FieldRows } from './FieldRows';
import { FrequencyFields } from './FrequencyFields';

/** The `frequencies` of a form. A row that stays empty isn't saved. */
export function FrequencyRows() {
  const { data: bands = [] } = useBands();

  return (
    <>
      <FieldRows
        name="frequencies"
        title="Group frequencies (optional)"
        hint="The frequencies that the Group often uses, in your own words, such as 146.520 MHz."
        rowLabel="Frequency"
        addLabel="Add Frequency"
        emptyRow={EMPTY_FREQUENCY}
        maxRows={MAX_FREQUENCIES}
      >
        {(rowName) => <FrequencyFields namePrefix={`${rowName}.`} bands={bands} />}
      </FieldRows>
      <BandsProblem />
    </>
  );
}
