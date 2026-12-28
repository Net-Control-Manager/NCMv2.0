import { readProblem } from '../../../lib/problem';
import { useCompletePasswordReset } from '../hooks/useCompletePasswordReset';
import { NewPasswordPanel } from './NewPasswordPanel';
import { NewResetLinkPanel } from './NewResetLinkPanel';
import { PasswordChangedPanel } from './PasswordChangedPanel';

/** Only sending the form uses up the link, not opening it: some mail programs open every link. */
export function ConfirmPasswordResetSteps({ token }: { token: string }) {
  const { data: reset, mutateAsync: completeReset, error } = useCompletePasswordReset();

  if (reset) return <PasswordChangedPanel account={reset.account} />;
  if (readProblem(error)?.code === 'LINK_INVALID') return <NewResetLinkPanel />;
  return <NewPasswordPanel onSubmit={(password) => completeReset({ token, password })} />;
}
