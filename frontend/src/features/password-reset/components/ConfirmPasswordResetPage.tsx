import { Page } from '../../../components/Page';
import { useLinkToken } from '../../../hooks/useLinkToken';
import { ConfirmPasswordResetSteps } from './ConfirmPasswordResetSteps';
import { NewResetLinkPanel } from './NewResetLinkPanel';

/** The page that a reset link opens, for Users and for Admins. */
export function ConfirmPasswordResetPage() {
  const token = useLinkToken();

  return (
    <Page title="Reset your password">
      {token ? <ConfirmPasswordResetSteps key={token} token={token} /> : <NewResetLinkPanel />}
    </Page>
  );
}
