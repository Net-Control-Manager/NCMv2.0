import { useFormContext } from 'react-hook-form';
import { Field } from './Field';
import { Select } from './Select';

interface SelectFieldProps {
  /** The field's name in the schema of the surrounding `Form`. */
  name: string;
  label: string;
  /** The text of each value. */
  options: Record<string, string>;
}

/** A `Select` in a form. */
export function SelectField({ name, label, options }: SelectFieldProps) {
  const { register } = useFormContext();

  return (
    <Field name={name} label={label}>
      {(fieldProps) => <Select {...register(name)} {...fieldProps} options={options} />}
    </Field>
  );
}
