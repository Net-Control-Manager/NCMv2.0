import { useFormContext } from 'react-hook-form';
import { Field } from './Field';
import styles from './TextAreaField.module.css';

interface TextAreaFieldProps {
  /** The field's name in the schema of the surrounding `Form`. */
  name: string;
  label: string;
  rows: number;
}

/** For source text, such as HTML. */
export function TextAreaField({ name, label, rows }: TextAreaFieldProps) {
  const { register } = useFormContext();

  return (
    <Field name={name} label={label}>
      {(fieldProps) => (
        <textarea
          {...register(name)}
          {...fieldProps}
          rows={rows}
          spellCheck={false}
          autoComplete="off"
          className={styles.input}
        />
      )}
    </Field>
  );
}
