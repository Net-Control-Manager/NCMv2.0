import { Button } from '../components/Button';
import { ErrorMessage } from '../components/ErrorMessage';
import { useSession } from '../hooks/useSession';
import { useLogOut } from '../hooks/useLogOut';

/**
 * Ends the login of a User or an Admin. Signing out a station is something else.
 * Not shown during an Admin's setup, because leaving it could lose the new recovery codes. An Admin
 * who acts as a User stops that first.
 */
export function LogOutButton({ onLoggedOut }: { onLoggedOut?: () => void }) {
  const { data: session } = useSession();
  const { mutate: logOut, isPending, isError } = useLogOut();

  const hasLogin = session?.visitor === 'USER' || session?.visitor === 'ADMIN';
  if (!hasLogin || session.owedStep === 'ADMIN_SETUP' || session.impersonation) return null;
  return (
    <>
      {isError && <ErrorMessage>You are still logged in. Try again.</ErrorMessage>}
      <Button
        variant="secondary"
        disabled={isPending}
        onClick={() => {
          logOut(undefined, { onSuccess: onLoggedOut });
        }}
      >
        Log out
      </Button>
    </>
  );
}
