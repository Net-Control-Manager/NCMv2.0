import { ButtonLink } from '../../../components/ButtonLink';
import { Page } from '../../../components/Page';
import { RequestLinkPanel } from '../../../components/RequestLinkPanel';
import { useRequestResetLink } from '../hooks/useRequestResetLink';

export function UserPasswordResetPage() {
  const { mutateAsync: requestLink } = useRequestResetLink('USER');

  return (
    <Page title="Reset your password">
      <RequestLinkPanel
        title="Forgot your password?"
        description="We send you a link to choose a new one."
        requestLink={requestLink}
        describeSent={(email) =>
          `If ${email} has an NCM account, we are sending it a link. It works once, for 15 minutes.`
        }
      >
        <ButtonLink to="/login" variant="secondary">
          Back to login
        </ButtonLink>
      </RequestLinkPanel>
    </Page>
  );
}
