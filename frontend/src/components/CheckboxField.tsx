import { useController } from 'react-hook-form';
import styles from './CheckboxField.module.css';

interface CheckboxFieldProps {
  /** The field's name in the schema of the surrounding `Form`. */
  name: string;
  label: string;
}

export function CheckboxField({ name, label }: CheckboxFieldProps) {
  const {
    field: { value, onChange, ...field },
    fieldState: { error },
    formState: { isSubmitting },
  } = useController<Record<string, boolean>>({ name });

  return (
    <div className={styles.field}>
      <label className={styles.label}>
        <input
          {...field}
          type="checkbox"
          checked={value}
          className={styles.box}
          aria-invalid={!!error}
          aria-readonly={isSubmitting}
          onChange={(event) => {
            // As in `Field`: nothing changes while the form is being saved.
            if (!isSubmitting) onChange(event);
          }}
        />
        {label}
      </label>
      {error && (
        <p role="alert" className={styles.error}>
          {error.message}
        </p>
      )}
    </div>
  );
}
