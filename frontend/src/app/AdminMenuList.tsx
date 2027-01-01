import { NavLink } from 'react-router';
import { ComingLater } from '../components/ComingLater';
import styles from './AdminMenuList.module.css';
import type { AdminMenuSection } from './adminMenuSections';

interface AdminMenuListProps {
  label: string | undefined;
  entries: AdminMenuSection['entries'];
  onChoose: (() => void) | undefined;
}

/** The pages of one section of the admin menu. */
export function AdminMenuList({ label: listLabel, entries, onChoose }: AdminMenuListProps) {
  return (
    <ul className={styles.list} aria-label={listLabel}>
      {entries.map(({ label, path }) => (
        <li key={label}>
          {path ? (
            <NavLink
              to={path}
              // Every other page is below this one, but isn't part of it.
              end={path === '/admin'}
              onClick={onChoose}
              className={({ isActive }) =>
                [styles.entry, isActive ? styles.current : styles.link].join(' ')
              }
            >
              {label}
            </NavLink>
          ) : (
            <div className={styles.entry}>
              <ComingLater label={label} />
            </div>
          )}
        </li>
      ))}
    </ul>
  );
}
