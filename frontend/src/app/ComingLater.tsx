import styles from './ComingLater.module.css';

/** The name of something in the admin portal that isn't built yet, so it can't be opened. */
export function ComingLater({ label }: { label: string }) {
  return (
    <span className={styles.item}>
      {label} <small className={styles.note}>coming later</small>
    </span>
  );
}
