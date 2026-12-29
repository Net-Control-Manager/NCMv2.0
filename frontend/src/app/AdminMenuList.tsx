import { NavLink } from 'react-router';
import styles from './AdminMenuList.module.css';
import type { AdminMenuSection } from './adminMenuSections';
import { ComingLater } from './ComingLater';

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
