import { useServerClock } from '../hooks/useServerClock';
import styles from './NetClock.module.css';

const LOCAL_TIME = new Intl.DateTimeFormat(undefined, { timeStyle: 'medium', hourCycle: 'h23' });

/** Date and time in UTC, such as "2025-11-02 19:42:10". */
function formatUtc(time: Date) {
  return time.toISOString().slice(0, 19).replace('T', ' ');
}

/** A timer isn't read out when it changes, so a screen reader doesn't speak every second. */
export function NetClock() {
  const { time, isUnavailable } = useServerClock();

  return (
    <div role="timer" aria-label="Clock" className={styles.clock}>
      {time ? (
        <>
          <p className={styles.local}>
            {LOCAL_TIME.format(time)} <small className={styles.label}>local time</small>
          </p>
          <p className={styles.utc}>{formatUtc(time)} UTC</p>
        </>
      ) : (
        <>
          <p aria-hidden="true" className={styles.local}>
            --:--:--
          </p>
          <p className={styles.utc}>
            {isUnavailable ? 'The time could not be loaded.' : 'Loading the time…'}
          </p>
        </>
      )}
    </div>
  );
}
