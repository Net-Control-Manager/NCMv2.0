import { useFormContext } from 'react-hook-form';
import styles from './CheckboxField.module.css';

interface CheckboxFieldProps {
  /** The field's name in the schema of the surrounding `Form`. */
  name: string;
  label: string;
}

export function CheckboxField({ name, label }: CheckboxFieldProps) {
  const { register, getFieldState, formState } = useFormContext();
  const { error } = getFieldState(name, formState);

  return (
    <div className={styles.field}>
      <label className={styles.label}>
        <input {...register(name)} type="checkbox" className={styles.box} aria-invalid={!!error} />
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
