import type { ListedStationResponse } from '../../../api';
import { Button } from '../../../components/Button';

interface StationRowActionsProps {
  station: ListedStationResponse;
  onEdit: () => void;
  onShowLocation: () => void;
  onManage: () => void;
}

/** Only a Station with a license has names and a location, and only an active one has more to change. */
export function StationRowActions({
  station,
  onEdit,
  onShowLocation,
  onManage,
}: StationRowActionsProps) {
  if (station.kind === 'TEMPORARY') return null;
  return (
    <>
      <Button variant="secondary" aria-label={`Edit names of ${station.callsign}`} onClick={onEdit}>
        Edit names
      </Button>
      <Button
        variant="secondary"
        aria-label={`Location of ${station.callsign}`}
        onClick={onShowLocation}
      >
        Location
      </Button>
      {station.status === 'ACTIVE' && (
        <Button variant="secondary" aria-label={`Manage ${station.callsign}`} onClick={onManage}>
          Manage
        </Button>
      )}
    </>
  );
}
