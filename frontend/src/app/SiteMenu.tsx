import { ComingLater } from '../components/ComingLater';
import { SignInPopup } from '../features/station-sign-in/components/SignInPopup';
import { isLoggedInAdmin, isLoggedInUser, useSession } from '../hooks/useSession';
import { AccountLink } from './AccountLink';
import { LogOutButton } from './LogOutButton';
import { SiteLink } from './SiteLink';
import styles from './SiteMenu.module.css';
import { StationSignOut } from './StationSignOut';
import { ThemeToggle } from './theme/ThemeToggle';

/**
 * Everything in the NCM header but the logo. `onChoose` is called after each choice except Night
 * mode, which is a setting: people look at the result, and may change it back.
 */
export function SiteMenu({ onChoose }: { onChoose: () => void }) {
  const { data: session } = useSession();

  return (
    <div className={styles.content}>
      <nav aria-label="NCM pages">
        <ul className={styles.pages}>
          <SiteLink to="/" onChoose={onChoose}>
            Home
          </SiteLink>
          <li className={styles.comingLater}>
            <ComingLater label="Start a Net" />
          </li>
          <li className={styles.comingLater}>
            <ComingLater label="Find a Net" />
          </li>
          {isLoggedInUser(session) && (
            <li className={styles.comingLater}>
              <ComingLater label="My Groups" />
            </li>
          )}
          {isLoggedInAdmin(session) && (
            <SiteLink to="/admin" onChoose={onChoose}>
              Admin portal
            </SiteLink>
          )}
          <li className={styles.comingLater}>
            <ComingLater label="Help" />
          </li>
        </ul>
      </nav>
      <div className={styles.visitor}>
        <SignInPopup onOpen={onChoose} />
        <StationSignOut onSignedOut={onChoose} />
        <AccountLink onChoose={onChoose} />
        <LogOutButton onLoggedOut={onChoose} />
        <ThemeToggle />
      </div>
    </div>
  );
}
