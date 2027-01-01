import { type ReactNode, useId, useRef } from 'react';
import { useFieldArray, useFormContext } from 'react-hook-form';
import { Button } from './Button';
import styles from './FieldRows.module.css';

interface FieldRowsProps {
  /** The array's name in the schema of the surrounding `Form`. */
  name: string;
  title: string;
  hint: string;
  /** What one row is, such as "Frequency". */
  rowLabel: string;
  addLabel: string;
  emptyRow: Record<string, string>;
  maxRows: number;
  /** The fields of one row. Their names start with the name of the row. */
  children: (rowName: string, index: number) => ReactNode;
}

/** A part of a form with any number of equal rows, such as the frequencies of a Group. */
export function FieldRows({
  name,
  title,
  hint,
  rowLabel,
  addLabel,
  emptyRow,
  maxRows,
  children,
}: FieldRowsProps) {
  const {
    control,
    formState: { isSubmitting },
  } = useFormContext();
  const { fields, append, remove } = useFieldArray({ control, name });
  const addButtonRef = useRef<HTMLButtonElement>(null);
  const hintId = useId();

  return (
    <fieldset className={styles.rows} aria-describedby={hintId}>
      <legend className={styles.title}>{title}</legend>
      <p id={hintId} className={styles.hint}>
        {hint}
      </p>
      {fields.map(({ id }, index) => {
        const label = `${rowLabel} ${(index + 1).toString()}`;
        return (
          <div key={id} role="group" aria-label={label} className={styles.row}>
            <div className={styles.fields}>{children(`${name}.${index.toString()}`, index)}</div>
            <Button
              variant="secondary"
              isUnavailable={isSubmitting}
              aria-label={`Remove ${label}`}
              onClick={() => {
                remove(index);
                addButtonRef.current?.focus();
              }}
            >
              Remove
            </Button>
          </div>
        );
      })}
      <Button
        ref={addButtonRef}
        variant="secondary"
        disabled={fields.length >= maxRows}
        isUnavailable={isSubmitting}
        onClick={() => {
          append(emptyRow);
        }}
      >
        {addLabel} <span aria-hidden="true">+</span>
      </Button>
    </fieldset>
  );
}
