import type { ClaimedStationResponse } from '../../../api';
import { useReleaseStation } from '../hooks/useReleaseStation';
import { SensitiveActionDialog } from '../../../components/SensitiveActionDialog';

interface ReleaseStationDialogProps {
  station: ClaimedStationResponse;
  isOpen: boolean;
  onClose: () => void;
}

export function ReleaseStationDialog({ station, isOpen, onClose }: ReleaseStationDialogProps) {
  return (
    <SensitiveActionDialog
      title={`Release ${station.callsign}?`}
      description="Your account can no longer act as this Station. Contact details and credentials saved for it are erased. Its callsign can then be used without an account again."
      confirmLabel="Release Station"
      action={useReleaseStation(station.id)}
      isOpen={isOpen}
      onClose={onClose}
    />
  );
}
