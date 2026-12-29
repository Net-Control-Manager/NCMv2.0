import { ButtonLink } from '../components/ButtonLink';
import styles from './AdminLinks.module.css';
import { ComingLater } from './ComingLater';

/** The links of the top bar. On a phone they are in the menu, because the bar has no room. */
export function AdminLinks({ onChoose }: { onChoose?: () => void }) {
  return (
    <div className={styles.links}>
      <ButtonLink to="/" variant="secondary" onClick={onChoose}>
        Public site
      </ButtonLink>
      <ButtonLink to="/admin/account" variant="secondary" onClick={onChoose}>
        Your account
      </ButtonLink>
      <ComingLater label="Notifications" />
    </div>
  );
}
