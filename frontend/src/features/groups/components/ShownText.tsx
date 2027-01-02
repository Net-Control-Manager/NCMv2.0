import styles from './ShownText.module.css';

/** A text without formatting, with the line breaks that its author typed. */
export function ShownText({ children }: { children: string }) {
  return <span className={styles.text}>{children}</span>;
}
