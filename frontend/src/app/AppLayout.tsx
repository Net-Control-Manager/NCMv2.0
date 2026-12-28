import { Outlet } from 'react-router';
import styles from './AppLayout.module.css';
import { LogOutButton } from './LogOutButton';
import { ThemeToggle } from './theme/ThemeToggle';

export function AppLayout() {
  return (
    <>
      <header className={styles.header}>
        <LogOutButton />
        <ThemeToggle />
      </header>
      <Outlet />
    </>
  );
}
