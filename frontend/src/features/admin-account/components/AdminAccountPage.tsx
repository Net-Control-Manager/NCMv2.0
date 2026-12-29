import { AdminPage } from '../../../components/AdminPage';
import { ButtonLink } from '../../../components/ButtonLink';
import { ButtonRow } from '../../../components/ButtonRow';
import { ErrorMessage } from '../../../components/ErrorMessage';
import { Panel } from '../../../components/Panel';
import { useOwnAdmin } from '../../../hooks/useOwnAdmin';
import styles from './AdminAccountPage.module.css';
import { AdminDetailsPanel } from './AdminDetailsPanel';
import { AdminEmailPanel } from './AdminEmailPanel';

/** The Admin's own account (spec A2.7 AC1). */
export function AdminAccountPage() {
  const { data: admin, isPending, isError } = useOwnAdmin();

  return (
    <AdminPage title="Your account">
      {isPending && <p role="status">Loading…</p>}
      {isError && <ErrorMessage>Your account could not be loaded.</ErrorMessage>}
      {admin && (
        <div className={styles.panels}>
          <AdminDetailsPanel admin={admin} />
          <AdminEmailPanel admin={admin} />
          <Panel
            title="Password"
            description="We send you a link to choose a new password. Your next login then needs a code, as always."
          >
            <ButtonRow>
              <ButtonLink to="/admin/password-reset" variant="secondary">
                Choose a new password
              </ButtonLink>
            </ButtonRow>
          </Panel>
        </div>
      )}
    </AdminPage>
  );
}
