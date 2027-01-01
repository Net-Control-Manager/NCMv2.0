import { useId, useRef } from 'react';
import { useFormContext } from 'react-hook-form';
import { Button } from '../../../components/Button';
import { TextField } from '../../../components/TextField';
import { NET_NAME_VARIABLES, type NetTemplateValues } from '../netTemplateRules';
import styles from './DefaultNetNameField.module.css';

/** With a button for each variable, which puts it where the cursor is (spec A3.4 AC3). */
export function DefaultNetNameField() {
  const { setValue, formState } = useFormContext<NetTemplateValues>();
  const inputRef = useRef<HTMLInputElement>(null);
  const titleId = useId();

  function insert(variable: string) {
    const input = inputRef.current;
    if (!input) return;
    const { value } = input;
    const start = input.selectionStart ?? value.length;
    const end = input.selectionEnd ?? start;
    setValue('defaultNetName', value.slice(0, start) + variable + value.slice(end), {
      shouldDirty: true,
      shouldValidate: formState.isSubmitted,
    });
    input.focus();
    input.setSelectionRange(start + variable.length, start + variable.length);
  }

  return (
    <div className={styles.part}>
      <TextField
        name="defaultNetName"
        label="Default net name"
        hint="New nets get this name. Each variable is replaced when the net is created."
        autoComplete="off"
        inputRef={inputRef}
      />
      <div role="group" aria-labelledby={titleId} className={styles.variables}>
        <span id={titleId} className={styles.title}>
          Insert a variable:
        </span>
        {NET_NAME_VARIABLES.map(({ variable, meaning }) => (
          <Button
            key={variable}
            variant="secondary"
            isUnavailable={formState.isSubmitting}
            onClick={() => {
              insert(variable);
            }}
          >
            {meaning} <span className={styles.variable}>{variable}</span>
          </Button>
        ))}
      </div>
    </div>
  );
}
