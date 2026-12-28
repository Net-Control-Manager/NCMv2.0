import type { SessionResponse } from '../../../api';
import { ButtonLink } from '../../../components/ButtonLink';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';
import { Page } from '../../../components/Page';
import { SecondFactorPanel } from '../../../components/SecondFactorPanel';
import { WithSession } from '../../../components/WithSession';
import { useLinkToken } from '../../../hooks/useLinkToken';
import { isLoggedInUser } from '../../../hooks/useSession';
import { ConfirmEmailChangePanel } from './ConfirmEmailChangePanel';
import { LogInToConfirmPanel } from './LogInToConfirmPanel';

const TITLE = 'Change your email address';

/**
 * The page that an email change link opens. The login happens here and not on the login page, so
 * the token never leaves this page: it would be lost on the way, or would have to be stored.
 */
export function ConfirmEmailChangePage() {
  const token = useLinkToken();

  if (token) {
    return (
      <WithSession>
        {(session) => <Page title={TITLE}>{currentStep(session, token)}</Page>}
      </WithSession>
    );
  }
  return (
    <Page title={TITLE}>
      <LinkRefusedPanel
        title="Open the link again"
        reason="This page works only right after you open the link in the email. If you already confirmed the change, your account page shows the new address."
      >
        <ButtonLink to="/account">Go to your account</ButtonLink>
      </LinkRefusedPanel>
    </Page>
  );
}

function currentStep(session: SessionResponse, token: string) {
  if (isLoggedInUser(session)) return <ConfirmEmailChangePanel key={token} token={token} />;
  if (session.visitor === 'USER') return <SecondFactorPanel />;
  return <LogInToConfirmPanel isAdmin={session.visitor === 'ADMIN'} />;
}
