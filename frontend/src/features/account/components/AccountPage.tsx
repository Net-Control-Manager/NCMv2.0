import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Page } from '../../../components/Page';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useAccount } from '../../../hooks/useAccount';
import { useSession } from '../../../hooks/useSession';
import { DeleteAccountPanel } from './DeleteAccountPanel';
import { EmailPanel } from './EmailPanel';
import { ChangePasswordPanel } from './ChangePasswordPanel';
import { PhoneNumberPanel } from './PhoneNumberPanel';
import { StationsPanel } from './StationsPanel';
import { TwoFactorPanel } from './TwoFactorPanel';

export function AccountPage() {
  const { data: account, isPending, error, refetch } = useAccount();
  // An Admin who acts as the User can't change how the User logs in (spec A2.7 AC11).
  const isImpersonated = !!useSession().data?.impersonation;

  return (
    <Page title="Your account">
      {account && (
        <>
          <StationsPanel />
          {!isImpersonated && <EmailPanel email={account.email} />}
          <PhoneNumberPanel phoneNumber={account.phoneNumber ?? ''} />
          {!isImpersonated && (
            <>
              <ChangePasswordPanel />
              <TwoFactorPanel />
              <DeleteAccountPanel email={account.email} />
            </>
          )}
        </>
      )}
      {!account && isPending && <p role="status">Loading…</p>}
      {!account && error && (
        <>
          <ProblemMessage error={error} />
          <ButtonRow>
            <Button onClick={() => void refetch()}>Try again</Button>
          </ButtonRow>
        </>
      )}
    </Page>
  );
}
