import type { SessionResponse } from '../../../api';
import { ButtonLink } from '../../../components/ButtonLink';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';
import { Page } from '../../../components/Page';
import { PasswordPanel } from '../../../components/PasswordPanel';
import { SecondFactorPanel } from '../../../components/SecondFactorPanel';
import { WithSession } from '../../../components/WithSession';
import { useLinkToken } from '../../../hooks/useLinkToken';
import { ConfirmAdminEmailPanel } from './ConfirmAdminEmailPanel';

const TITLE = 'Change your Admin email address';

const LOG_IN = (
  <PasswordPanel
    account="ADMIN"
    title="Log in to confirm"
    description="This link is for an Admin account. Log in to that account with its old email address. The new one works after you confirm it in the next step."
  >
    <ButtonLink to="/admin/password-reset" variant="secondary">
      Forgot your password?
    </ButtonLink>
  </PasswordPanel>
);

/**
 * The page that an Admin's email change link opens. The login happens here and not on the login
 * page, so the token never leaves this page.
 */
export function ConfirmAdminEmailPage() {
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
        reason="This page works only right after you open the link in the email. If you already confirmed the change, log in with the new address."
      >
        <ButtonLink to="/admin/login">Go to the Admin login</ButtonLink>
      </LinkRefusedPanel>
    </Page>
  );
}

function currentStep({ visitor, owedStep }: SessionResponse, token: string) {
  if (visitor === 'ADMIN' && owedStep === 'NONE') {
    return <ConfirmAdminEmailPanel key={token} token={token} />;
  }
  if (visitor === 'ADMIN' && owedStep === 'SECOND_FACTOR') return <SecondFactorPanel />;
  return LOG_IN;
}
