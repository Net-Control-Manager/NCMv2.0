import { Link } from 'react-router';
import styles from './NumberCard.module.css';

interface NumberCardProps {
  label: string;
  value: number;
  /** What the number is about, or what it means. */
  note: string;
  /** The page with the details. */
  to: string;
  /** For a number that should be 0. */
  isProblem?: boolean;
}

export function NumberCard({ label, value, note, to, isProblem }: NumberCardProps) {
  return (
    <li className={isProblem ? styles.problem : styles.card}>
      <Link to={to} className={styles.link}>
        {label}
      </Link>
      <span className={styles.value}>{value.toLocaleString()}</span>
      <span className={styles.note}>{note}</span>
    </li>
  );
}
