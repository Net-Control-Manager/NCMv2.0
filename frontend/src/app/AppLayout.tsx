import { Outlet } from 'react-router';
import { AccountLink } from './AccountLink';
import styles from './AppLayout.module.css';
import { LogOutButton } from './LogOutButton';
import { ThemeToggle } from './theme/ThemeToggle';

export function AppLayout() {
  return (
    <>
      <header className={styles.header}>
        <AccountLink />
        <LogOutButton />
        <ThemeToggle />
      </header>
      <Outlet />
    </>
  );
}
