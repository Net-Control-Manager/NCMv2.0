import { ButtonLink } from '../../../components/ButtonLink';
import { Page } from '../../../components/Page';
import { RequestLinkPanel } from '../../../components/RequestLinkPanel';
import { useRequestResetLink } from '../hooks/useRequestResetLink';

export function AdminPasswordResetPage() {
  const { mutateAsync: requestLink } = useRequestResetLink('ADMIN');

  return (
    <Page title="Reset your Admin password">
      <RequestLinkPanel
        title="Forgot your password?"
        description="For administrators of NCM only. We send you a link to choose a new one."
        requestLink={requestLink}
        describeSent={(email) =>
          `If ${email} has an Admin account, we are sending it a link. It works once, for 15 minutes.`
        }
      >
        <ButtonLink to="/admin/login" variant="secondary">
          Back to login
        </ButtonLink>
      </RequestLinkPanel>
    </Page>
  );
}
