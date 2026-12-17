import { Outlet } from 'react-router';
import styles from './AppLayout.module.css';
import { ThemeToggle } from './theme/ThemeToggle';

export function AppLayout() {
  return (
    <>
      <header className={styles.header}>
        <ThemeToggle />
      </header>
      <Outlet />
    </>
  );
}
