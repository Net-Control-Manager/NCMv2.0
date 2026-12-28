import { Button } from '../../../components/Button';
import { ButtonLink } from '../../../components/ButtonLink';
import { ErrorMessage } from '../../../components/ErrorMessage';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';
import { useLogOut } from '../../../hooks/useLogOut';

/**
 * The API gives the same answer for another User's link, which still works for that User. After
 * the logout, this page asks for a login and still has the link.
 */
export function EmailChangeRefusedPanel({ email }: { email: string }) {
  const { mutate: logOut, isPending, isError } = useLogOut();

  return (
    <LinkRefusedPanel
      reason={`It was already used or cancelled, is too old, or belongs to another account. You are logged in as ${email}.`}
    >
      {isError && <ErrorMessage>You are still logged in. Try again.</ErrorMessage>}
      <Button
        disabled={isPending}
        onClick={() => {
          logOut();
        }}
      >
        Use another account
      </Button>
      <ButtonLink to="/account" variant="secondary">
        Go to your account
      </ButtonLink>
    </LinkRefusedPanel>
  );
}
