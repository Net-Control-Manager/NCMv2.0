import styles from './LongText.module.css';

/** Text with line breaks that can be longer than the screen, such as a log line. */
export function LongText({ children }: { children: string }) {
  return <pre className={styles.text}>{children}</pre>;
}
