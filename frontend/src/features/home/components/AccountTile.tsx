import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { isLoggedInAdmin, isLoggedInUser, useSession } from '../../../hooks/useSession';
import { HomeTile } from './HomeTile';

const SIGN_IN = { icon: 'user', label: 'Sign in to NCM' } as const;

/** The way in, or to the visitor's own pages once they are logged in. */
export function AccountTile() {
  const { data: session } = useSession();
  const { open: openSignInPopup } = useDialogAddress('signin');

  if (!session) return null;
  if (session.visitor === 'GUEST') return <HomeTile {...SIGN_IN} onClick={openSignInPopup} />;
  if (isLoggedInUser(session)) return <HomeTile icon="user" label="My Account" to="/account" />;
  if (isLoggedInAdmin(session)) return <HomeTile icon="user" label="Admin portal" to="/admin" />;
  // Signed in with a callsign, or a login step is missing. The popup is for guests only.
  return <HomeTile {...SIGN_IN} to={session.visitor === 'ADMIN' ? '/admin/login' : '/login'} />;
}
