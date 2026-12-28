import { ButtonLink } from '../components/ButtonLink';
import { isLoggedInUser, useSession } from '../hooks/useSession';

/** Only Users have an account page. */
export function AccountLink() {
  const { data: session } = useSession();

  if (!isLoggedInUser(session)) return null;
  return (
    <ButtonLink to="/account" variant="secondary">
      Your account
    </ButtonLink>
  );
}
