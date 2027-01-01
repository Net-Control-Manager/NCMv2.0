import { useRef } from 'react';
import { useController } from 'react-hook-form';
import { Button } from './Button';
import { Field } from './Field';
import styles from './LogoField.module.css';

/** The `logo` field of a form: a file, or undefined. The site's security rules allow no preview. */
export function LogoField({ label }: { label: string }) {
  const {
    field: { value, onChange, onBlur },
  } = useController<{ logo?: File }, 'logo'>({ name: 'logo' });
  const inputRef = useRef<HTMLInputElement>(null);

  function removeFile() {
    if (inputRef.current) {
      inputRef.current.value = '';
      inputRef.current.focus();
    }
    onChange(undefined);
  }

  return (
    <div className={styles.logo}>
      <Field
        name="logo"
        label={label}
        hint="A JPG or PNG picture of at most 5 MB. A square one looks best."
      >
        {(fieldProps) => (
          <input
            {...fieldProps}
            ref={inputRef}
            type="file"
            accept="image/jpeg,image/png"
            className={styles.input}
            onBlur={onBlur}
            onChange={(event) => {
              onChange(event.target.files?.[0]);
            }}
          />
        )}
      </Field>
      {value && (
        <Button variant="secondary" onClick={removeFile}>
          Remove logo
        </Button>
      )}
    </div>
  );
}
