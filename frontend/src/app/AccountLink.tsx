import { ButtonLink } from '../components/ButtonLink';
import { isLoggedInAdmin, isLoggedInUser, useSession } from '../hooks/useSession';

/** To the User's account page, or to the admin portal. */
export function AccountLink() {
  const { data: session } = useSession();

  if (isLoggedInAdmin(session)) {
    return (
      <ButtonLink to="/admin" variant="secondary">
        Admin portal
      </ButtonLink>
    );
  }
  if (!isLoggedInUser(session)) return null;
  return (
    <ButtonLink to="/account" variant="secondary">
      Your account
    </ButtonLink>
  );
}
