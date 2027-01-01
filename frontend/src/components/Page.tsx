import type { ReactNode } from 'react';
import styles from './Page.module.css';

interface PageProps {
  title: string;
  /** Buttons for the whole page, at the right of its title. */
  actions?: ReactNode;
  /** For lists and cards. */
  isWide?: boolean;
  children?: ReactNode;
}

export function Page({ title, actions, isWide, children }: PageProps) {
  return (
    <main className={[styles.page, isWide && styles.wide].filter(Boolean).join(' ')}>
      {actions ? (
        <div className={styles.top}>
          <h1 className={styles.title}>{title}</h1>
          {actions}
        </div>
      ) : (
        <h1 className={[styles.title, styles.centered].join(' ')}>{title}</h1>
      )}
      {children}
    </main>
  );
}
