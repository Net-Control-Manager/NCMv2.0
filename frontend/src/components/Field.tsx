import { type ReactNode, useId } from 'react';
import { useFormContext } from 'react-hook-form';
import styles from './Field.module.css';
import { HiddenText } from './HiddenText';

export interface FieldInputProps {
  id: string;
  'aria-invalid': boolean;
  'aria-describedby': string | undefined;
  /**
   * While the form is being saved. Otherwise what someone types then would be lost when the answer
   * comes. Not `disabled`, because that takes the focus away.
   */
  readOnly: boolean;
}

interface FieldProps {
  /** The field's name in the schema of the surrounding `Form`. */
  name: string;
  label: string;
  hint?: string;
  isLabelHidden?: boolean;
  children: (inputProps: FieldInputProps) => ReactNode;
}

/** For an input that a `label` element can't name, such as an editor. */
export const labelIdOf = (inputId: string) => `${inputId}-label`;

/** The label, the hint and the error around an input. */
export function Field({ name, label, hint, isLabelHidden, children }: FieldProps) {
  const { getFieldState, formState } = useFormContext();
  const { error } = getFieldState(name, formState);
  const inputId = useId();
  const hintId = useId();
  const errorId = useId();

  const labelElement = (
    <label id={labelIdOf(inputId)} htmlFor={inputId} className={styles.label}>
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
      {children({
        id: inputId,
        'aria-invalid': !!error,
        'aria-describedby':
          [hint && hintId, error && errorId].filter(Boolean).join(' ') || undefined,
        readOnly: formState.isSubmitting,
      })}
      {error && (
        <p id={errorId} className={styles.error}>
          {error.message}
        </p>
      )}
    </div>
  );
}
