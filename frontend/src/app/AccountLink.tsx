import { ButtonLink } from '../components/ButtonLink';
import { isLoggedInUser, useSession } from '../hooks/useSession';

/** To the User's account page. It stands beside "Log out" (spec A3.2 AC1). */
export function AccountLink({ onChoose }: { onChoose: () => void }) {
  const { data: session } = useSession();

  if (!isLoggedInUser(session)) return null;
  return (
    <ButtonLink to="/account" variant="secondary" onClick={onChoose}>
      My Account
    </ButtonLink>
  );
}
