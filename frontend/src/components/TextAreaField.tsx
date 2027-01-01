import { useFormContext } from 'react-hook-form';
import { Field } from './Field';
import styles from './TextAreaField.module.css';

interface TextAreaFieldProps {
  /** The field's name in the schema of the surrounding `Form`. */
  name: string;
  label: string;
  rows: number;
  /** For normal text. Without it, the field is for source text, such as HTML. */
  isProse?: boolean;
}

/** For text of several lines. */
export function TextAreaField({ name, label, rows, isProse }: TextAreaFieldProps) {
  const { register } = useFormContext();

  return (
    <Field name={name} label={label}>
      {(fieldProps) => (
        <textarea
          {...register(name)}
          {...fieldProps}
          rows={rows}
          spellCheck={!!isProse}
          autoComplete="off"
          className={[styles.input, isProse ? styles.prose : styles.source].join(' ')}
        />
      )}
    </Field>
  );
}
