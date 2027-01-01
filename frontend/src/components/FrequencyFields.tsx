import { SelectField } from './SelectField';
import { TextField } from './TextField';

interface FrequencyFieldsProps {
  /** Such as `frequencies.0.` in a form with several. */
  namePrefix?: string;
  /** The name of the field for the Band. */
  bandName?: string;
  /** The Bands to choose from. */
  bands: { id: string; name: string }[];
  frequencyLabel?: string;
}

/** One frequency of a Group or a Net Template. */
export function FrequencyFields({
  namePrefix = '',
  bandName = 'bandId',
  bands,
  frequencyLabel = 'Frequency',
}: FrequencyFieldsProps) {
  const options = Object.fromEntries(bands.map(({ id, name }) => [id, name]));

  return (
    <>
      <SelectField
        name={`${namePrefix}${bandName}`}
        label="Band"
        options={{ '': 'Choose a Band', ...options }}
      />
      <TextField name={`${namePrefix}frequency`} label={frequencyLabel} autoComplete="off" />
      <TextField
        name={`${namePrefix}backupFrequency`}
        label="Backup (optional)"
        autoComplete="off"
      />
    </>
  );
}
