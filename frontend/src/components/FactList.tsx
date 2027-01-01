import type { ReactNode } from 'react';
import styles from './FactList.module.css';

interface FactListProps {
  /** Each with its name. One without a value is left out. */
  facts: readonly (readonly [string, ReactNode])[];
}

/** Short facts side by side, such as those of a location, where nothing can be changed. */
export function FactList({ facts }: FactListProps) {
  return (
    <dl className={styles.facts}>
      {facts
        .filter(([, value]) => Boolean(value))
        .map(([label, value]) => (
          <div key={label} className={styles.fact}>
            <dt className={styles.label}>{label}</dt>
            <dd className={styles.value}>{value}</dd>
          </div>
        ))}
    </dl>
  );
}
