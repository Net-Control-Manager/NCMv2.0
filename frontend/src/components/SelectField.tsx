import { useFormContext, useWatch } from 'react-hook-form';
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
  const { register, control } = useFormContext<Record<string, string>>();
  // Otherwise a value whose text comes into the list a moment later would never be shown.
  const value = useWatch({ control, name });

  return (
    <Field name={name} label={label}>
      {({ readOnly, ...fieldProps }) => (
        <Select
          {...register(name)}
          {...fieldProps}
          options={options}
          value={value}
          lockedValue={readOnly ? value : undefined}
        />
      )}
    </Field>
  );
}
