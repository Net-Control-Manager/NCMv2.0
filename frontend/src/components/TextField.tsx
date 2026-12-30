import type { ComponentProps } from 'react';
import { useFormContext } from 'react-hook-form';
import { Field } from './Field';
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
  const { register } = useFormContext();

  return (
    <Field name={name} label={label} hint={hint} isLabelHidden={isLabelHidden}>
      {(fieldProps) => (
        <input
          {...(isMasked && NOT_REMEMBERED)}
          {...inputProps}
          {...register(name)}
          {...fieldProps}
          className={[
            styles.input,
            isMasked && styles.masked,
            isInCapitals && styles.capitals,
            isCentered && styles.centered,
          ]
            .filter(Boolean)
            .join(' ')}
        />
      )}
    </Field>
  );
}
