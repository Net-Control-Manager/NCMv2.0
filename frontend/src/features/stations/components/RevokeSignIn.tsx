import { revokeStationToken, type StationTokenResponse } from '../../../api';
import { SensitiveActionButton } from '../../../components/SensitiveActionButton';
import { useStationAction } from '../hooks/useStationAction';

interface RevokeSignInProps {
  signIn: StationTokenResponse;
  onDone: (message: string) => void;
}

export function RevokeSignIn({ signIn: { id, callsign }, onDone }: RevokeSignInProps) {
  return (
    <SensitiveActionButton
      label="Revoke"
      accessibleLabel={`Revoke a sign-in of ${callsign}`}
      title="Revoke this sign-in?"
      description={`One browser is no longer signed in as ${callsign}. A temporary Station ends with it. Anyone can sign in again with a callsign that nobody has claimed.`}
      action={useStationAction(() => revokeStationToken({ path: { id } }))}
      onDone={() => {
        onDone(`A sign-in of ${callsign} is revoked.`);
      }}
    />
  );
}
