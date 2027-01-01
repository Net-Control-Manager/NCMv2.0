import type { ReactNode } from 'react';
import styles from './AdminPage.module.css';

interface AdminPageProps {
  title: string;
  children: ReactNode;
}

/** A page of the admin portal. It uses the whole width beside the menu. */
export function AdminPage({ title, children }: AdminPageProps) {
  return (
    <main className={styles.page}>
      <h1 className={styles.title}>{title}</h1>
      {children}
    </main>
  );
}
