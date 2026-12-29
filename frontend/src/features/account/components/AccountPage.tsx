import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Page } from '../../../components/Page';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useAccount } from '../../../hooks/useAccount';
import { DeleteAccountPanel } from './DeleteAccountPanel';
import { EmailPanel } from './EmailPanel';
import { ChangePasswordPanel } from './ChangePasswordPanel';
import { PhoneNumberPanel } from './PhoneNumberPanel';
import { StationsPanel } from './StationsPanel';
import { TwoFactorPanel } from './TwoFactorPanel';

export function AccountPage() {
  const { data: account, isPending, error, refetch } = useAccount();

  return (
    <Page title="Your account">
      {account && (
        <>
          <StationsPanel />
          <EmailPanel email={account.email} />
          <PhoneNumberPanel phoneNumber={account.phoneNumber ?? ''} />
          <ChangePasswordPanel />
          <TwoFactorPanel />
          <DeleteAccountPanel email={account.email} />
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
