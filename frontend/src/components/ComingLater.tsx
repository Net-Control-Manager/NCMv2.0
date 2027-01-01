import styles from './ComingLater.module.css';

interface ComingLaterProps {
  label: string;
  isCentered?: boolean;
}

/** The name of something that isn't built yet, so it can't be opened. */
export function ComingLater({ label, isCentered }: ComingLaterProps) {
  return (
    <span className={[styles.item, isCentered && styles.centered].filter(Boolean).join(' ')}>
      {label} <small className={styles.note}>coming later</small>
    </span>
  );
}
