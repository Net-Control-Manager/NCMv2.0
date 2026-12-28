import { Button } from '../../../components/Button';
import { ButtonLink } from '../../../components/ButtonLink';
import { ButtonRow } from '../../../components/ButtonRow';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';
import { Panel } from '../../../components/Panel';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useAccount } from '../../../hooks/useAccount';
import { readProblem } from '../../../lib/problem';
import { useConfirmEmailChange } from '../hooks/useConfirmEmailChange';
import { EmailChangeRefusedPanel } from './EmailChangeRefusedPanel';

const ACCOUNT_LINK = <ButtonLink to="/account">Go to your account</ButtonLink>;

/** Only the button uses up the link, not opening it: some mail programs open every link. */
export function ConfirmEmailChangePanel({ token }: { token: string }) {
  const { data: account } = useAccount();
  const { mutate: confirm, isPending, isSuccess, error } = useConfirmEmailChange();
  const email = account?.email ?? 'your User account';

  if (isSuccess) {
    return (
      <Panel title="Your email address is changed" description={`You now log in with ${email}.`}>
        <ButtonRow>{ACCOUNT_LINK}</ButtonRow>
      </Panel>
    );
  }
  switch (readProblem(error)?.code) {
    case 'LINK_INVALID':
      return <EmailChangeRefusedPanel email={email} />;
    case 'EMAIL_IN_USE':
      return (
        <LinkRefusedPanel
          title="This address already has an account"
          reason="Someone signed up with it after you asked for the change. Your email address stays as it is."
        >
          {ACCOUNT_LINK}
        </LinkRefusedPanel>
      );
    default:
      return (
        <Panel
          title="Confirm your new email address"
          description={`You are logged in as ${email}. After you confirm, you log in with the new address, and NCM sends its emails there.`}
        >
          {error && <ProblemMessage error={error} />}
          <ButtonRow>
            <Button
              disabled={isPending}
              onClick={() => {
                confirm(token);
              }}
            >
              Confirm new address
            </Button>
          </ButtonRow>
        </Panel>
      );
  }
}
