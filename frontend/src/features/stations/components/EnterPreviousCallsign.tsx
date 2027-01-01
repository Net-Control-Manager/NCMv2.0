import { useState } from 'react';
import { Button } from '../../../components/Button';
import type { StationActionProps } from '../stationActionProps';
import { PreviousCallsignDialog } from './PreviousCallsignDialog';

export function EnterPreviousCallsign(props: StationActionProps) {
  const [isOpen, setIsOpen] = useState(false);

  return (
    <>
      <Button
        variant="secondary"
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Enter previous callsign
      </Button>
      {isOpen && (
        <PreviousCallsignDialog
          {...props}
          onClose={() => {
            setIsOpen(false);
          }}
        />
      )}
    </>
  );
}
