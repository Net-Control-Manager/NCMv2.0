import { z } from 'zod';
import type { ClaimedStationResponse } from '../../../api';
import { Dialog } from '../../../components/Dialog';
import { Form } from '../../../components/Form';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useClaimStation } from '../hooks/useClaimStation';

const schema = z.object({ address: z.string().trim().min(1, 'Enter the address.').max(200) });

interface ClaimStationDialogProps {
  callsign: string;
  onClaimed: (station: ClaimedStationResponse) => void;
  onClose: () => void;
}

/** The second step of a claim: only the holder should know the address (spec A2.5 §3.1). */
export function ClaimStationDialog({ callsign, onClaimed, onClose }: ClaimStationDialogProps) {
  const form = useSchemaForm(schema, { address: '' });
  const { mutateAsync: claim } = useClaimStation();

  return (
    <Dialog
      title={`Is ${callsign} your callsign?`}
      description="Enter only the street line of your address, exactly as it appears on your FCC license."
      isOpen
      onClose={onClose}
    >
      <Form
        form={form}
        onSubmit={async ({ address }) => {
          onClaimed(await claim({ callsign, address }));
        }}
        submitLabel="Connect Station"
      >
        <TextField
          name="address"
          label="Address on your FCC license"
          hint="Leave out the city, state and ZIP code. Example: 123 N Main St. If the license says St, type St, not Street. If it has only a PO box, enter the PO box."
          autoComplete="address-line1"
        />
      </Form>
    </Dialog>
  );
}
