import styles from './AdminMenu.module.css';
import { AdminMenuList } from './AdminMenuList';
import { ADMIN_MENU_SECTIONS } from './adminMenuSections';

interface AdminMenuProps {
  /** Called when a page is chosen. */
  onChoose?: () => void;
}

export function AdminMenu({ onChoose }: AdminMenuProps) {
  return (
    <nav className={styles.menu} aria-label="Admin pages">
      {ADMIN_MENU_SECTIONS.map(({ title, subtitle, entries }) => (
        <div key={title ?? 'top'}>
          {title && <p className={styles.title}>{title}</p>}
          {subtitle && <p className={styles.subtitle}>{subtitle}</p>}
          <AdminMenuList label={title} entries={entries} onChoose={onChoose} />
        </div>
      ))}
    </nav>
  );
}
