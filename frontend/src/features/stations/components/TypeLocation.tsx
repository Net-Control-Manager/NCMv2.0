import { useState } from 'react';
import { Button } from '../../../components/Button';
import type { StationActionProps } from '../stationActionProps';
import { TypeLocationDialog } from './TypeLocationDialog';

export function TypeLocation(props: StationActionProps) {
  const [isOpen, setIsOpen] = useState(false);

  return (
    <>
      <Button
        variant="secondary"
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Type a location
      </Button>
      {isOpen && (
        <TypeLocationDialog
          {...props}
          onClose={() => {
            setIsOpen(false);
          }}
        />
      )}
    </>
  );
}
