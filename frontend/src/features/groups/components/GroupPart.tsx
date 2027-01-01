import { type ReactNode, useId } from 'react';
import styles from './GroupPart.module.css';

/** One of several things in a section of a Group's page, such as its logo. */
export function GroupPart({ title, children }: { title: string; children: ReactNode }) {
  const titleId = useId();

  return (
    <section className={styles.part} aria-labelledby={titleId}>
      <h3 id={titleId} className={styles.title}>
        {title}
      </h3>
      {children}
    </section>
  );
}
