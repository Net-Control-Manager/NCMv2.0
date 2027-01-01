import { Navigate, useLocation } from 'react-router';
import { ButtonLink } from '../../../components/ButtonLink';
import { ButtonRow } from '../../../components/ButtonRow';
import { Page } from '../../../components/Page';
import { Panel } from '../../../components/Panel';
import { ACCOUNT_DELETED } from '../hooks/useDeleteAccount';

/** Only after a deletion, so a link to this page can't frighten anyone. */
export function AccountDeletedPage() {
  const { state } = useLocation() as { state: unknown };

  if (state !== ACCOUNT_DELETED) return <Navigate to="/" replace />;
  return (
    <Page title="Account deleted">
      <Panel
        title="Your account is deleted"
        description="You are logged out everywhere. NCM keeps the account's data, except the claim of its Stations, and an Admin can restore the account. We are sending you an email about this."
      >
        <ButtonRow>
          <ButtonLink to="/">Go to the home page</ButtonLink>
        </ButtonRow>
      </Panel>
    </Page>
  );
}
