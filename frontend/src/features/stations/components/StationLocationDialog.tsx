import type { ListedStationResponse } from '../../../api';
import { Dialog } from '../../../components/Dialog';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useStationLocation } from '../hooks/useStationLocation';
import { StationLocation } from './StationLocation';

interface StationLocationDialogProps {
  station: ListedStationResponse;
  onClose: () => void;
}

/** Where a Station is, with a map (spec A2.7 AC17). */
export function StationLocationDialog({ station, onClose }: StationLocationDialogProps) {
  const { data: location, error } = useStationLocation(Number(station.id));

  return (
    <Dialog
      title={`Location of ${station.callsign}`}
      description="City, state and ZIP code are from the FCC license."
      isWide
      isOpen
      onClose={onClose}
    >
      {error && <ProblemMessage error={error} />}
      {!location && !error && <p>Loading…</p>}
      {location && <StationLocation callsign={station.callsign} location={location} />}
    </Dialog>
  );
}
