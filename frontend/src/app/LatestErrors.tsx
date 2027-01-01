import type { SystemErrorSummaryResponse } from '../api';
import { DateTime } from '../components/DateTime';
import { ERROR_KINDS } from '../lib/errorKinds';
import styles from './LatestErrors.module.css';

export function LatestErrors({ errors }: { errors: SystemErrorSummaryResponse[] }) {
  return (
    <ul className={styles.list} aria-label="Latest errors">
      {errors.map(({ id, kind, subject, lastAt }) => (
        <li key={id} className={styles.error}>
          <strong>{ERROR_KINDS[kind]}</strong>
          <div>{subject}</div>
          <small className={styles.time}>
            <DateTime value={lastAt} />
          </small>
        </li>
      ))}
    </ul>
  );
}
