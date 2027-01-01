import { type ReactNode, useId } from 'react';
import styles from './SectionBox.module.css';

interface SectionBoxProps {
  title: string;
  /** Buttons for the whole box, at the right of its title. */
  actions?: ReactNode;
  /** Keeps the box in the page, but nobody sees or reaches it. */
  isHidden?: boolean;
  children: ReactNode;
}

/** A part of a page with its title in a band, for pages with several boxes beside each other. */
export function SectionBox({ title, actions, isHidden, children }: SectionBoxProps) {
  const titleId = useId();

  return (
    <section className={styles.box} aria-labelledby={titleId} hidden={isHidden}>
      <div className={styles.band}>
        <h2 id={titleId} className={styles.title}>
          {title}
        </h2>
        {actions && <div className={styles.actions}>{actions}</div>}
      </div>
      <div className={styles.content}>{children}</div>
    </section>
  );
}
