import { Link, Outlet, useLocation } from 'react-router';
import styles from './AdminLayout.module.css';
import { AdminLinks } from './AdminLinks';
import { AdminMenu } from './AdminMenu';
import { AdminMenuButton } from './AdminMenuButton';
import { LogOutButton } from './LogOutButton';
import { Logo } from './Logo';
import { Notifications } from './Notifications';
import { ThemeToggle } from './theme/ThemeToggle';

/** The frame of every page of the admin portal (spec A2.7 AC1). */
export function AdminLayout() {
  const { pathname } = useLocation();

  return (
    <div className={styles.frame}>
      <header className={styles.topBar} data-theme="night">
        <div className={styles.menuButton}>
          <AdminMenuButton />
        </div>
        <Link to="/admin" className={styles.logo}>
          <Logo /> Admin
        </Link>
        <div className={styles.links}>
          <AdminLinks />
        </div>
        <Notifications key={pathname} />
        <ThemeToggle />
        <LogOutButton />
      </header>
      <aside className={styles.sideMenu}>
        <AdminMenu />
      </aside>
      <div className={styles.body}>
        <Outlet />
      </div>
    </div>
  );
}
