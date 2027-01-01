import { type ReactNode, useId } from 'react';
import styles from './NumberSection.module.css';

interface NumberSectionProps {
  title: string;
  /** `NumberCard`s. */
  children: ReactNode;
}

export function NumberSection({ title, children }: NumberSectionProps) {
  const titleId = useId();

  return (
    <section aria-labelledby={titleId}>
      <h2 id={titleId} className={styles.title}>
        {title}
      </h2>
      <ul className={styles.cards}>{children}</ul>
    </section>
  );
}
