import { ButtonRow } from '../../../components/ButtonRow';
import { Dialog } from '../../../components/Dialog';
import type { StationActionProps } from '../stationActionProps';
import { describeLocation, KIND_LABELS } from '../stationTexts';
import { EnterPreviousCallsign } from './EnterPreviousCallsign';
import { ResetLocation } from './ResetLocation';
import { TypeLocation } from './TypeLocation';

interface StationDialogProps extends StationActionProps {
  onClose: () => void;
}

/** What an Admin can do with an active licensed Station (spec A2.7 AC14 to AC16). */
export function StationDialog({ station, onDone, onClose }: StationDialogProps) {
  const actionProps = {
    station,
    onDone: (message: string) => {
      onDone(message);
      onClose();
    },
  };

  return (
    <Dialog
      title={station.callsign}
      description={`${KIND_LABELS[station.kind]} Station. Location: ${describeLocation(station)}.`}
      isOpen
      onClose={onClose}
    >
      <ButtonRow>
        <TypeLocation {...actionProps} />
        <ResetLocation {...actionProps} />
        {station.kind === 'HAM' && <EnterPreviousCallsign {...actionProps} />}
      </ButtonRow>
    </Dialog>
  );
}
