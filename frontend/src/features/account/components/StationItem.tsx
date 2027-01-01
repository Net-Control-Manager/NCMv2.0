import { useState } from 'react';
import type { ClaimedStationResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { useChooseStation } from '../hooks/useChooseStation';
import { PanelItem } from './PanelItem';
import { ReleaseStationDialog } from './ReleaseStationDialog';

const KINDS = { HAM: 'Ham Station', GMRS: 'GMRS Station' };

interface StationItemProps {
  station: ClaimedStationResponse;
  /** Whether the User acts as this Station now. */
  isCurrent: boolean;
}

export function StationItem({ station, isCurrent }: StationItemProps) {
  const [isReleasing, setIsReleasing] = useState(false);
  const { mutate: choose, isPending, error } = useChooseStation();

  return (
    <PanelItem
      title={`${KINDS[station.kind]}: ${station.callsign}`}
      explanation={explain(station, isCurrent)}
      error={error}
    >
      {!station.isDeactivated && !isCurrent && (
        <Button
          isBusy={isPending}
          onClick={() => {
            choose(station.id);
          }}
        >
          Act as {station.callsign}
        </Button>
      )}
      <Button
        variant="secondary"
        onClick={() => {
          setIsReleasing(true);
        }}
      >
        Release {station.callsign}
      </Button>
      <ReleaseStationDialog
        station={station}
        isOpen={isReleasing}
        onClose={() => {
          setIsReleasing(false);
        }}
      />
    </PanelItem>
  );
}

function explain(station: ClaimedStationResponse, isCurrent: boolean) {
  if (station.isDeactivated) {
    return "This Station is deactivated, because the FCC has no active license for it. You can't act as it until the license is active again.";
  }
  return isCurrent ? 'You act as this Station.' : "You don't act as this Station now.";
}
