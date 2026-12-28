import { type ComponentProps, useId } from 'react';
import { useFormContext } from 'react-hook-form';
import styles from './TextField.module.css';

interface TextFieldProps extends Omit<ComponentProps<'input'>, 'className' | 'id' | 'name'> {
  /** The field's name in the schema of the surrounding `Form`. */
  name: string;
  label: string;
  hint?: string;
}

export function TextField({ name, label, hint, ...inputProps }: TextFieldProps) {
  const { register, getFieldState, formState } = useFormContext();
  const { error } = getFieldState(name, formState);
  const inputId = useId();
  const hintId = useId();
  const errorId = useId();

  return (
    <div className={styles.field}>
      <label htmlFor={inputId} className={styles.label}>
        {label}
      </label>
      {hint && (
        <p id={hintId} className={styles.hint}>
          {hint}
        </p>
      )}
      <input
        {...inputProps}
        {...register(name)}
        id={inputId}
        className={styles.input}
        aria-invalid={!!error}
        aria-describedby={[hint && hintId, error && errorId].filter(Boolean).join(' ') || undefined}
      />
      {error && (
        <p id={errorId} className={styles.error}>
          {error.message}
        </p>
      )}
    </div>
  );
}
