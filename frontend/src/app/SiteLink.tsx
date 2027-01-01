import type { ReactNode } from 'react';
import { NavLink } from 'react-router';
import styles from './SiteLink.module.css';

interface SiteLinkProps {
  to: string;
  onChoose: () => void;
  children: ReactNode;
}

/** One entry in the list of the NCM header's pages. */
export function SiteLink({ to, onChoose, children }: SiteLinkProps) {
  return (
    <li>
      <NavLink
        to={to}
        end
        onClick={onChoose}
        className={({ isActive }) =>
          [styles.link, isActive && styles.current].filter(Boolean).join(' ')
        }
      >
        {children}
      </NavLink>
    </li>
  );
}
