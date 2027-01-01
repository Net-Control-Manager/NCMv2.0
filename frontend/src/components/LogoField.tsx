import { type SyntheticEvent, useRef } from 'react';
import { useController } from 'react-hook-form';
import { Button } from './Button';
import { Field } from './Field';
import styles from './LogoField.module.css';

interface LogoFieldProps {
  label: string;
  /** For the button that forgets the chosen file. */
  removeLabel?: string;
}

/** Browsers have no read-only file field, so nothing opens or drops a file while it is saved. */
function refuse(event: SyntheticEvent) {
  event.preventDefault();
}

/** The `logo` field of a form: a file, or undefined. The site's security rules allow no preview. */
export function LogoField({ label, removeLabel = 'Remove logo' }: LogoFieldProps) {
  const {
    field: { value, onChange, onBlur },
    formState: { defaultValues, isSubmitting },
  } = useController<{ logo?: File }, 'logo'>({ name: 'logo' });
  const inputRef = useRef<HTMLInputElement>(null);
  // The browser doesn't let a page fill in a file, so it is named here.
  const keptFile = value === defaultValues?.logo ? value : undefined;
  const choice = keptFile ? `${keptFile.name} is still chosen. You can replace it with a` : 'A';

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
        hint={`${choice} JPG or PNG picture of at most 5 MB. A square one looks best.`}
      >
        {({ readOnly, ...fieldProps }) => (
          <input
            {...fieldProps}
            ref={inputRef}
            type="file"
            aria-disabled={readOnly}
            onClick={readOnly ? refuse : undefined}
            onDrop={readOnly ? refuse : undefined}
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
        <Button variant="secondary" isUnavailable={isSubmitting} onClick={removeFile}>
          {removeLabel}
        </Button>
      )}
    </div>
  );
}
