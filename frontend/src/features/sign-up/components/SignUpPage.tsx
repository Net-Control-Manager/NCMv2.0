import { ButtonLink } from '../../../components/ButtonLink';
import { Page } from '../../../components/Page';
import { RequestLinkPanel } from '../../../components/RequestLinkPanel';
import { useRequestSignUpLink } from '../hooks/useRequestSignUpLink';

/** The answer is the same whether or not the address has an account (spec A2.2 AC8). */
export function SignUpPage() {
  const { mutateAsync: requestLink } = useRequestSignUpLink();

  return (
    <Page title="Sign up">
      <RequestLinkPanel
        title="Create your NCM account"
        description="We send you a link. Open it to choose your password."
        requestLink={requestLink}
        describeSent={(email) =>
          `We are sending an email to ${email}. A sign-up link works once, for 24 hours.`
        }
      >
        <ButtonLink to="/login" variant="secondary">
          I already have an account
        </ButtonLink>
      </RequestLinkPanel>
    </Page>
  );
}
