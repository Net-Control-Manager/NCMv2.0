import { Button } from '../../../components/Button';
import { ButtonLink } from '../../../components/ButtonLink';
import { ButtonRow } from '../../../components/ButtonRow';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';
import { Panel } from '../../../components/Panel';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { readProblem } from '../../../lib/problem';
import { useConfirmAdminEmail } from '../hooks/useConfirmAdminEmail';

const ADMIN_LINK = <ButtonLink to="/admin/external-service-keys">Go to the Admin pages</ButtonLink>;

/** Only the button uses up the link, not opening it: some mail programs open every link. */
export function ConfirmAdminEmailPanel({ token }: { token: string }) {
  const { mutate: confirm, isPending, isSuccess, error } = useConfirmAdminEmail();

  if (isSuccess) {
    return (
      <Panel
        title="Your email address is changed"
        description="From now on, log in to your Admin account with the new address."
      >
        <ButtonRow>{ADMIN_LINK}</ButtonRow>
      </Panel>
    );
  }
  switch (readProblem(error)?.code) {
    case 'LINK_INVALID':
      return (
        <LinkRefusedPanel reason="It was already used or cancelled, is too old, or belongs to another Admin. If it is for another account of yours, log out, open the link in the email again, and log in to that account.">
          {ADMIN_LINK}
        </LinkRefusedPanel>
      );
    case 'EMAIL_IN_USE':
      return (
        <LinkRefusedPanel
          title="This address already has an Admin account"
          reason="It was added after the change was requested. Your email address stays as it is."
        >
          {ADMIN_LINK}
        </LinkRefusedPanel>
      );
    default:
      return (
        <Panel
          title="Confirm your new email address"
          description="After you confirm, you log in to your Admin account with the new address, and NCM sends its emails there."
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
