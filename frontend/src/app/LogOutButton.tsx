import { Button } from '../components/Button';
import { ErrorMessage } from '../components/ErrorMessage';
import { useSession } from '../hooks/useSession';
import { useLogOut } from '../hooks/useLogOut';

/**
 * Ends the login of a User or an Admin. Signing out a station is something else.
 * Not shown during an Admin's setup, because leaving it could lose the new recovery codes.
 */
export function LogOutButton() {
  const { data: session } = useSession();
  const { mutate: logOut, isPending, isError } = useLogOut();

  const hasLogin = session?.visitor === 'USER' || session?.visitor === 'ADMIN';
  if (!hasLogin || session.owedStep === 'ADMIN_SETUP') return null;
  return (
    <>
      {isError && <ErrorMessage>You are still logged in. Try again.</ErrorMessage>}
      <Button
        variant="secondary"
        disabled={isPending}
        onClick={() => {
          logOut();
        }}
      >
        Log out
      </Button>
    </>
  );
}
