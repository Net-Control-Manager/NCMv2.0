import { type FieldValues, useFormContext } from 'react-hook-form';
import { Button } from '../../../components/Button';
import { ErrorMessage } from '../../../components/ErrorMessage';
import type { FormConflict } from '../hooks/useVersionedForm';
import styles from './ConflictNotice.module.css';

interface ConflictNoticeProps<Values extends FieldValues, Name extends string> {
  /** What the other manager changed, such as "the Group". */
  subject: string;
  conflict: FormConflict<Name>;
  labels: Record<Name, string>;
  /** What is saved in a field, as text. Empty if there is nothing. */
  describe: (field: Name, saved: Values) => string;
  /** The fields that differ. */
  findChanged: (one: Values, other: Values) => Name[];
  onDiscard: () => void;
}

/**
 * In a `useVersionedForm`, after another manager saved first. It says what would be replaced, so
 * nobody overwrites it without knowing (spec A3.3 AC6).
 */
export function ConflictNotice<Values extends FieldValues, Name extends string>({
  subject,
  conflict: { takenOver },
  labels,
  describe,
  findChanged,
  onDiscard,
}: ConflictNoticeProps<Values, Name>) {
  const { watch, formState } = useFormContext<Values>();
  const saved = formState.defaultValues as Values;

  return (
    <div className={styles.conflict}>
      <ErrorMessage>
        Another manager changed {subject} first, so your changes aren&apos;t saved yet. Save again
        to replace these entries with yours:
      </ErrorMessage>
      <ul className={styles.saved}>
        {findChanged(watch(), saved).map((field) => (
          <li key={field}>
            {labels[field]}:{' '}
            <span className={styles.value}>{describe(field, saved) || '(empty)'}</span>
          </li>
        ))}
      </ul>
      {takenOver.length > 0 && (
        <p className={styles.takenOver}>
          Changed by the other manager, and already shown here:{' '}
          {takenOver.map((field) => labels[field]).join(', ')}.
        </p>
      )}
      <Button variant="secondary" isUnavailable={formState.isSubmitting} onClick={onDiscard}>
        Discard my changes
      </Button>
    </div>
  );
}
