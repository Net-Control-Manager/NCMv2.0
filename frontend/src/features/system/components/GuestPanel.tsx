import { ButtonLink } from '../../../components/ButtonLink';
import { ButtonRow } from '../../../components/ButtonRow';
import { Panel } from '../../../components/Panel';
import { isLoggedInUser, useSession } from '../../../hooks/useSession';

/** The way in for a guest, and for a User who left the login before entering their code. */
export function GuestPanel() {
  const { data: session } = useSession();

  if (!session || session.visitor === 'ADMIN' || isLoggedInUser(session)) return null;
  return (
    <Panel title="Sign into NCM" description="Use your NCM account">
      <ButtonRow>
        <ButtonLink to="/login">
          Log in <span aria-hidden="true">»</span>
        </ButtonLink>
        <ButtonLink to="/signup" variant="secondary">
          Sign up
        </ButtonLink>
      </ButtonRow>
    </Panel>
  );
}
