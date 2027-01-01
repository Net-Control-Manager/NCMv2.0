import { useFieldArray, useFormContext } from 'react-hook-form';
import { MAX_FREQUENCIES } from '../../../lib/groupRules';
import { isSameName } from '../../../lib/names';
import { isEmptyFrequency, type NetTemplateValues } from '../netTemplateRules';

/**
 * The frequency rows of a Net Template, which follow the chosen Bands (spec A3.4 AC5). Everything
 * that adds or removes a row goes through this one `useFieldArray`: `setValue` would leave fields
 * of removed rows behind, which mix with the others later.
 */
export function useNetFrequencyRows() {
  const { control, getValues } = useFormContext<NetTemplateValues>();
  const { fields, append, remove } = useFieldArray({ control, name: 'frequencies' });

  function addEmpty() {
    append({ band: '', frequency: '', backupFrequency: '' });
  }

  /** Unless there is one already, such as after removing the Band and choosing it again. */
  function addRowOf(band: string) {
    const rows = getValues('frequencies');
    if (rows.length >= MAX_FREQUENCIES || rows.some((row) => isSameName(row.band, band))) return;
    // The focus stays in the field for the next Band.
    append({ band, frequency: '', backupFrequency: '' }, { shouldFocus: false });
  }

  /** A row with something typed in it stays. */
  function removeEmptyRowsOf(band: string) {
    const indexes = getValues('frequencies').flatMap((row, index) =>
      isSameName(row.band, band) && isEmptyFrequency(row) ? [index] : [],
    );
    if (indexes.length > 0) remove(indexes);
  }

  return { rows: { fields, remove }, addEmpty, addRowOf, removeEmptyRowsOf };
}
