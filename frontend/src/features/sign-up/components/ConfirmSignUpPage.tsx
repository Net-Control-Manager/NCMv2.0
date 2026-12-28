import { Navigate } from 'react-router';
import { Page } from '../../../components/Page';
import { WithSession } from '../../../components/WithSession';
import { useLinkToken } from '../../../hooks/useLinkToken';
import { ConfirmSignUpSteps } from './ConfirmSignUpSteps';
import { NewSignUpLinkPanel } from './NewSignUpLinkPanel';

/** The page that a sign-up link opens. */
export function ConfirmSignUpPage() {
  const token = useLinkToken();

  if (token) {
    return (
      <Page title="Sign up">
        <ConfirmSignUpSteps key={token} token={token} />
      </Page>
    );
  }
  return (
    <WithSession>
      {({ visitor }) =>
        // A reload after the account was made: the User is logged in, and the link is used up.
        visitor === 'USER' ? (
          <Navigate to="/" replace />
        ) : (
          <Page title="Sign up">
            <NewSignUpLinkPanel />
          </Page>
        )
      }
    </WithSession>
  );
}
