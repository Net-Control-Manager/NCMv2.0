import type { ExternalServiceKeyStatusResponse } from '../../../api';
import styles from './KeyStatus.module.css';

const DATE_FORMAT = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' });

interface KeyStatusProps extends Pick<ExternalServiceKeyStatusResponse, 'updatedAt'> {
  isJustSaved: boolean;
}

/** A screen reader reads this out when it changes. */
export function KeyStatus({ updatedAt, isJustSaved }: KeyStatusProps) {
  return (
    <p role="status" className={styles.status}>
      {isJustSaved && 'Saved. '}
      {updatedAt ? (
        <>
          This key is set. Last changed{' '}
          <time dateTime={updatedAt}>{DATE_FORMAT.format(new Date(updatedAt))}</time>.
        </>
      ) : (
        'This key is not set.'
      )}
    </p>
  );
}
