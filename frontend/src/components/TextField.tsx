import { type ComponentProps, useId } from 'react';
import { useFormContext } from 'react-hook-form';
import { HiddenText } from './HiddenText';
import styles from './TextField.module.css';

/** Keeps a value out of the browser's form history, spelling check and keyboard suggestions. */
const NOT_REMEMBERED = {
  autoComplete: 'off',
  autoCapitalize: 'none',
  autoCorrect: 'off',
  spellCheck: false,
};

interface TextFieldProps extends Omit<ComponentProps<'input'>, 'className' | 'id' | 'name'> {
  /** The field's name in the schema of the surrounding `Form`. */
  name: string;
  label: string;
  hint?: string;
  /** Only for a field that a heading beside it explains. Screen readers still read the label. */
  isLabelHidden?: boolean;
  isCentered?: boolean;
  /** Shows what is typed in capitals, but keeps it as it is. */
  isInCapitals?: boolean;
  /**
   * For a secret that isn't a login. The value is hidden, but a real password field would make the
   * browser offer to save it. Use `type="password"` for passwords.
   */
  isMasked?: boolean;
}

export function TextField({
  name,
  label,
  hint,
  isLabelHidden,
  isCentered,
  isInCapitals,
  isMasked,
  ...inputProps
}: TextFieldProps) {
  const { register, getFieldState, formState } = useFormContext();
  const { error } = getFieldState(name, formState);
  const inputId = useId();
  const hintId = useId();
  const errorId = useId();

  const labelElement = (
    <label htmlFor={inputId} className={styles.label}>
      {label}
    </label>
  );

  return (
    <div className={styles.field}>
      {isLabelHidden ? <HiddenText>{labelElement}</HiddenText> : labelElement}
      {hint && (
        <p id={hintId} className={styles.hint}>
          {hint}
        </p>
      )}
      <input
        {...(isMasked && NOT_REMEMBERED)}
        {...inputProps}
        {...register(name)}
        id={inputId}
        className={[
          styles.input,
          isMasked && styles.masked,
          isInCapitals && styles.capitals,
          isCentered && styles.centered,
        ]
          .filter(Boolean)
          .join(' ')}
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
