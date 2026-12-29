import { Link, Outlet } from 'react-router';
import { ButtonLink } from '../components/ButtonLink';
import styles from './AdminLayout.module.css';
import { AdminMenu } from './AdminMenu';
import { AdminMenuButton } from './AdminMenuButton';
import { ComingLater } from './ComingLater';
import { LogOutButton } from './LogOutButton';
import { ThemeToggle } from './theme/ThemeToggle';

/** The frame of every page of the admin portal (spec A2.7 AC1). */
export function AdminLayout() {
  return (
    <div className={styles.frame}>
      <header className={styles.topBar}>
        <div className={styles.menuButton}>
          <AdminMenuButton />
        </div>
        <Link to="/admin" className={styles.logo}>
          NCM Admin
        </Link>
        <ButtonLink to="/" variant="secondary">
          Public site
        </ButtonLink>
        <ComingLater label="Your account" />
        <ComingLater label="Notifications" />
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
