import { ButtonLink } from '../../../components/ButtonLink';
import styles from './ReadOnlyNotice.module.css';

/** Above everything of a Group that an Admin can see but not change (spec A3.7 AC3). */
export function ReadOnlyNotice() {
  return (
    <p className={styles.notice}>
      Read-only. Only a manager of the Group can change this. To do it for one, act as that User
      from the list of{' '}
      <ButtonLink variant="link" to="/admin/users">
        Users
      </ButtonLink>
      .
    </p>
  );
}
