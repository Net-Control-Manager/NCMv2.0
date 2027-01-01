import type { ReactNode, Ref } from 'react';
import type { GroupFrequencyResponse } from '../../../api';
import { ButtonRow } from '../../../components/ButtonRow';
import styles from './FrequencyItem.module.css';

interface FrequencyItemProps {
  ref?: Ref<HTMLLIElement>;
  frequency: GroupFrequencyResponse;
  /** Shown in place of everything else. */
  editor?: ReactNode;
  /** The buttons. */
  children: ReactNode;
}

/** The row of one frequency of a Group. */
export function FrequencyItem({ ref, frequency, editor, children }: FrequencyItemProps) {
  const { bandName, backupFrequency } = frequency;

  return (
    <li ref={ref} className={styles.item}>
      {editor || (
        <div className={styles.row}>
          <p className={styles.text}>
            <strong>{frequency.frequency}</strong> · {bandName}
            {backupFrequency && ` · Backup: ${backupFrequency}`}
          </p>
          <ButtonRow>{children}</ButtonRow>
        </div>
      )}
    </li>
  );
}
