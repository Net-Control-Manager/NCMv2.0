import { Button } from '../components/Button';
import { ErrorMessage } from '../components/ErrorMessage';
import { useSession } from '../hooks/useSession';
import { useSignOutStation } from '../hooks/useSignOutStation';
import styles from './StationSignOut.module.css';

/** For a visitor who is signed in with a callsign and no account (spec A2.5 AC17). */
export function StationSignOut({ onSignedOut }: { onSignedOut?: () => void }) {
  const { data: session } = useSession();
  const { mutate: signOut, isPending, isError } = useSignOutStation();

  if (session?.visitor !== 'STATION') return null;
  return (
    <>
      {isError && <ErrorMessage>You are still signed in. Try again.</ErrorMessage>}
      <span className={styles.callsign}>{session.stationCallsign}</span>
      <Button
        variant="secondary"
        disabled={isPending}
        onClick={() => {
          signOut(undefined, { onSuccess: onSignedOut });
        }}
      >
        Sign out
      </Button>
    </>
  );
}
