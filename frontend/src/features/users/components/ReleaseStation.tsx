import { type ClaimedStationResponse, releaseUserStation } from '../../../api';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';
import { SensitiveActionButton } from '../../../components/SensitiveActionButton';

interface ReleaseStationProps extends UserActionProps {
  station: ClaimedStationResponse;
}

export function ReleaseStation({ user, station, onDone }: ReleaseStationProps) {
  return (
    <SensitiveActionButton
      label={`Release ${station.callsign}`}
      title="Release this Station?"
      description={`${station.callsign} no longer belongs to ${user.email}, and the details that the User added to it are deleted. We tell the User by email.`}
      action={useUserAction(() =>
        releaseUserStation({ path: { id: user.id, stationId: station.id } }),
      )}
      onDone={() => {
        onDone(`${station.callsign} is released.`);
      }}
    />
  );
}
