import { SelectField } from './SelectField';
import { TextField } from './TextField';

interface FrequencyFieldsProps {
  /** Such as `frequencies.0.` in a form with several. */
  namePrefix?: string;
  /** The Bands to choose from. */
  bands: { id: string; name: string }[];
}

/** One frequency of a Group. */
export function FrequencyFields({ namePrefix = '', bands }: FrequencyFieldsProps) {
  const options = Object.fromEntries(bands.map(({ id, name }) => [id, name]));

  return (
    <>
      <SelectField
        name={`${namePrefix}bandId`}
        label="Band"
        options={{ '': 'Choose a Band', ...options }}
      />
      <TextField name={`${namePrefix}frequency`} label="Frequency" autoComplete="off" />
      <TextField
        name={`${namePrefix}backupFrequency`}
        label="Backup (optional)"
        autoComplete="off"
      />
    </>
  );
}
