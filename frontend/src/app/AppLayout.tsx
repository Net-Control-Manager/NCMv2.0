import { Outlet } from 'react-router';
import { SignInPopup } from '../features/station-sign-in/components/SignInPopup';
import { AccountLink } from './AccountLink';
import styles from './AppLayout.module.css';
import { LogOutButton } from './LogOutButton';
import { StationSignOut } from './StationSignOut';
import { ThemeToggle } from './theme/ThemeToggle';

export function AppLayout() {
  return (
    <>
      <header className={styles.header}>
        <SignInPopup />
        <StationSignOut />
        <AccountLink />
        <LogOutButton />
        <ThemeToggle />
      </header>
      <Outlet />
    </>
  );
}
