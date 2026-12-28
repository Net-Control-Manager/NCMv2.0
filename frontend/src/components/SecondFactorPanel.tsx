import { useSession } from '../hooks/useSession';
import { Panel } from './Panel';
import { SecondFactorChoice } from './SecondFactorChoice';

const SECOND_STEP = 'This is the second step of your login.';

/** Spec A2.2 AC24. */
const EMAIL_CODES_BLOCKED =
  "Your password was reset by email, so NCM can't email you a code for this login. Use a code from your authenticator app or a recovery code. After that, you can get codes by email again.";

export function SecondFactorPanel() {
  const { data: session } = useSession();

  return (
    <Panel
      title="Enter your code"
      description={session?.areEmailCodesBlocked ? EMAIL_CODES_BLOCKED : SECOND_STEP}
    >
      <SecondFactorChoice />
    </Panel>
  );
}
