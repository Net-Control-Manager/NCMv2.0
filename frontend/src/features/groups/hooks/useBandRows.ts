import { useFormContext } from 'react-hook-form';
import { MAX_FREQUENCIES } from '../../../lib/groupRules';
import { isSameName } from '../../../lib/names';
import { type FrequencyRow, isEmptyFrequency, type NetTemplateValues } from '../netTemplateRules';

/** Keeps the frequency rows together with the chosen Bands (spec A3.4 AC5). */
export function useBandRows() {
  const { getValues, setValue } = useFormContext<NetTemplateValues>();

  function change(rows: FrequencyRow[]) {
    setValue('frequencies', rows, { shouldDirty: true });
  }

  /** Unless there is one already, such as after removing the Band and choosing it again. */
  function addRowOf(band: string) {
    const rows = getValues('frequencies');
    if (rows.length >= MAX_FREQUENCIES || rows.some((row) => isSameName(row.band, band))) return;
    change([...rows, { band, frequency: '', backupFrequency: '' }]);
  }

  /** A row with something typed in it stays. */
  function removeEmptyRowsOf(band: string) {
    const rows = getValues('frequencies');
    const kept = rows.filter((row) => !isSameName(row.band, band) || !isEmptyFrequency(row));
    if (kept.length < rows.length) change(kept);
  }

  return { addRowOf, removeEmptyRowsOf };
}
