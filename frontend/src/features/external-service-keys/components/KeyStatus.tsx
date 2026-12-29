import type { ExternalServiceKeyStatusResponse } from '../../../api';
import { DateTime } from '../../../components/DateTime';
import styles from './KeyStatus.module.css';

interface KeyStatusProps extends Pick<ExternalServiceKeyStatusResponse, 'updatedAt'> {
  isJustSaved: boolean;
}

export function KeyStatus({ updatedAt, isJustSaved }: KeyStatusProps) {
  return (
    <p role="status" className={styles.status}>
      {isJustSaved && 'Saved. '}
      {updatedAt ? (
        <>
          This key is set. Last changed <DateTime value={updatedAt} />.
        </>
      ) : (
        'This key is not set.'
      )}
    </p>
  );
}
