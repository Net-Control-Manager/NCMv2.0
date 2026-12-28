import type { ReactNode } from 'react';
import { Link } from 'react-router';
import buttonStyles from './Button.module.css';
import styles from './ButtonLink.module.css';

interface ButtonLinkProps {
  to: string;
  variant?: 'primary' | 'secondary';
  children: ReactNode;
}

/** A link to another page that looks like a `Button`. */
export function ButtonLink({ to, variant = 'primary', children }: ButtonLinkProps) {
  return (
    <Link to={to} className={[buttonStyles.button, buttonStyles[variant], styles.link].join(' ')}>
      {children}
    </Link>
  );
}
