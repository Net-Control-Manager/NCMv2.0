import type { ReactNode } from 'react';
import styles from './SignInOption.module.css';

interface SignInOptionProps {
  title: string;
  description: string;
  /** Above the title. An option without one has its text and its controls side by side. */
  icon?: ReactNode;
  children: ReactNode;
}

/** One of the choices in the sign-in popup. */
export function SignInOption({ title, description, icon, children }: SignInOptionProps) {
  return (
    <section className={[styles.option, icon ? styles.column : styles.row].join(' ')}>
      <div>
        {icon && <div className={styles.icon}>{icon}</div>}
        <h3 className={styles.title}>{title}</h3>
        <p className={styles.description}>{description}</p>
      </div>
      {children}
    </section>
  );
}
