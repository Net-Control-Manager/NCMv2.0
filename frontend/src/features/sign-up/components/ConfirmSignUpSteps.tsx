import { readProblem } from '../../../lib/problem';
import { useCompleteSignUp } from '../hooks/useCompleteSignUp';
import { ChoosePasswordPanel } from './ChoosePasswordPanel';
import { EmailInUsePanel } from './EmailInUsePanel';
import { NewSignUpLinkPanel } from './NewSignUpLinkPanel';
import { TwoFactorOffer } from './TwoFactorOffer';

/** Only sending the form uses up the link, not opening it: some mail programs open every link. */
export function ConfirmSignUpSteps({ token }: { token: string }) {
  const { mutateAsync: completeSignUp, isSuccess, error } = useCompleteSignUp();

  if (isSuccess) return <TwoFactorOffer />;
  switch (readProblem(error)?.code) {
    case 'LINK_INVALID':
      return <NewSignUpLinkPanel />;
    case 'EMAIL_IN_USE':
      return <EmailInUsePanel />;
    default:
      return <ChoosePasswordPanel onSubmit={(choices) => completeSignUp({ token, ...choices })} />;
  }
}
