import { Navigate } from 'react-router';
import { Page } from '../../../components/Page';
import { WithSession } from '../../../components/WithSession';
import { useLinkToken } from '../../../hooks/useLinkToken';
import { AcceptInvitationSteps } from './AcceptInvitationSteps';
import { InvitationRefusedPanel } from './InvitationRefusedPanel';

const TITLE = 'Become an Admin';

/** The page that an Admin's invitation link opens. */
export function AdminInvitationPage() {
  const token = useLinkToken();

  if (token) {
    return (
      <Page title={TITLE}>
        <AcceptInvitationSteps key={token} token={token} />
      </Page>
    );
  }
  return (
    <WithSession>
      {({ visitor }) =>
        // A reload after the password was saved: the Admin is logged in, and the link is used up.
        visitor === 'ADMIN' ? (
          <Navigate to="/admin/login" replace />
        ) : (
          <Page title={TITLE}>
            <InvitationRefusedPanel />
          </Page>
        )
      }
    </WithSession>
  );
}
