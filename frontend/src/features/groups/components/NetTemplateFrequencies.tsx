import { useFormContext } from 'react-hook-form';
import { ChoicesProblem } from '../../../components/ChoicesProblem';
import { ChipsField } from '../../../components/ChipsField';
import { FieldRows } from '../../../components/FieldRows';
import { FrequencyFields } from '../../../components/FrequencyFields';
import { useBands } from '../../../hooks/useBands';
import { MAX_FREQUENCIES } from '../../../lib/groupRules';
import { useNetFrequencyRows } from '../hooks/useNetFrequencyRows';
import {
  isEmptyFrequency,
  type NetEntry,
  type NetTemplateValues,
  whyNotChosen,
} from '../netTemplateRules';

/** The Bands and the frequencies of a Net Template (spec A3.4 AC4, AC5). */
export function NetTemplateFrequencies({ bands }: { bands: NetEntry[] }) {
  const bandsQuery = useBands();
  const { watch } = useFormContext<NetTemplateValues>();
  const { rows, addEmpty, addRowOf, removeEmptyRowsOf } = useNetFrequencyRows();
  const typed = watch('frequencies');
  const known = bands.map(({ name }) => name);
  // Also the Band of a row that stayed after its Band was removed.
  const names = [...new Set([...known, ...watch('bands'), ...typed.map(({ band }) => band)])];
  // Empty rows aren't saved, so the first one of the others becomes the primary frequency.
  const primary = Math.max(
    typed.findIndex((row) => !isEmptyFrequency(row)),
    0,
  );

  return (
    <>
      <ChipsField
        name="bands"
        newName="newBand"
        label="Net Bands (optional)"
        hint="Choose Bands or type your own. Each gets a row for its frequency below."
        chosenLabel="Chosen Bands"
        suggestions={known}
        whyNotAdded={whyNotChosen}
        onAdd={addRowOf}
        onRemove={removeEmptyRowsOf}
      />
      <ChoicesProblem choices={bandsQuery} name="Bands" />
      <FieldRows
        name="frequencies"
        rows={rows}
        onAdd={addEmpty}
        title="Net Frequencies (optional)"
        hint="In your own words, such as 146.520 MHz. The first one is the primary frequency. Rows without a frequency aren't saved."
        rowLabel="Frequency"
        addLabel="Add Frequency"
        maxRows={MAX_FREQUENCIES}
      >
        {(rowName, index) => (
          <FrequencyFields
            namePrefix={`${rowName}.`}
            bandName="band"
            bands={names.filter(Boolean).map((name) => ({ id: name, name }))}
            frequencyLabel={index === primary ? 'Primary frequency' : undefined}
          />
        )}
      </FieldRows>
    </>
  );
}
