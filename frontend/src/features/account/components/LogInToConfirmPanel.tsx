import { ButtonLink } from '../../../components/ButtonLink';
import { PasswordPanel } from '../../../components/PasswordPanel';

const HOW_TO_LOG_IN =
  'Log in with your old email address. The new one works after you confirm it in the next step.';

export function LogInToConfirmPanel({ isAdmin }: { isAdmin: boolean }) {
  return (
    <PasswordPanel
      account="USER"
      title={isAdmin ? 'This link is for a User account' : 'Log in to confirm'}
      description={
        isAdmin
          ? `You are logged in as an Admin, and logging in here ends that. ${HOW_TO_LOG_IN}`
          : HOW_TO_LOG_IN
      }
    >
      <ButtonLink to="/password-reset" variant="secondary">
        Forgot your password?
      </ButtonLink>
    </PasswordPanel>
  );
}
