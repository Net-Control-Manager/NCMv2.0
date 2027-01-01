import { isLoggedInAdmin, isLoggedInUser, useSession } from '../hooks/useSession';
import { SiteLink } from './SiteLink';

/** To the User's account page, or to the admin portal. */
export function AccountLink({ onChoose }: { onChoose: () => void }) {
  const { data: session } = useSession();

  if (isLoggedInAdmin(session)) {
    return (
      <SiteLink to="/admin" onChoose={onChoose}>
        Admin portal
      </SiteLink>
    );
  }
  if (!isLoggedInUser(session)) return null;
  return (
    <SiteLink to="/account" onChoose={onChoose}>
      My Account
    </SiteLink>
  );
}
