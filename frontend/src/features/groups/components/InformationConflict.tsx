import { useFormContext } from 'react-hook-form';
import { Button } from '../../../components/Button';
import { ErrorMessage } from '../../../components/ErrorMessage';
import type { GroupInformation } from '../../../lib/groupRules';
import styles from './InformationConflict.module.css';

const FIELD_LABELS = {
  name: 'Group name',
  callsign: 'Callsign',
  groupType: 'Group Type',
  website: 'Website',
  description: 'Description',
} as const;

const FIELDS = Object.keys(FIELD_LABELS) as (keyof typeof FIELD_LABELS)[];

/**
 * In the form, after another manager saved first. It says what would be replaced, so nobody
 * overwrites it without knowing (spec A3.3 AC6).
 */
export function InformationConflict({ onDiscard }: { onDiscard: () => void }) {
  const { watch, formState } = useFormContext<GroupInformation>();
  const typed = watch();
  const saved = formState.defaultValues ?? {};
  const replaced = FIELDS.filter((field) => typed[field] !== saved[field]);

  return (
    <div className={styles.conflict}>
      <ErrorMessage>
        Another manager changed the Group first, so your changes aren&apos;t saved yet. Save again
        to replace these entries with yours:
      </ErrorMessage>
      <ul className={styles.saved}>
        {replaced.map((field) => (
          <li key={field}>
            {FIELD_LABELS[field]}: <span className={styles.value}>{saved[field] || '(empty)'}</span>
          </li>
        ))}
      </ul>
      <Button variant="secondary" isUnavailable={formState.isSubmitting} onClick={onDiscard}>
        Discard my changes
      </Button>
    </div>
  );
}
