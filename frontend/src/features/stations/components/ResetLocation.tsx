import { resetStationLocation } from '../../../api';
import { SensitiveActionButton } from '../../../components/SensitiveActionButton';
import { useStationAction } from '../hooks/useStationAction';
import type { StationActionProps } from '../stationActionProps';

export function ResetLocation({ station, onDone }: StationActionProps) {
  return (
    <SensitiveActionButton
      label="Reset to license address"
      title="Reset the location?"
      description={`NCM looks up the address on the FCC license of ${station.callsign} again. That can take some seconds. If it isn't found, the location stays as it is.`}
      action={useStationAction(() =>
        resetStationLocation({
          path: { id: Number(station.id) },
          body: { version: station.version },
        }),
      )}
      onDone={() => {
        onDone(`The location of ${station.callsign} is the license address again.`);
      }}
    />
  );
}
