import { z } from 'zod';
import { enterPreviousCallsign } from '../../../api';
import { CallsignField } from '../../../components/CallsignField';
import { Dialog } from '../../../components/Dialog';
import { Form } from '../../../components/Form';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { callsignRule } from '../../../lib/formRules';
import { useStationAction } from '../hooks/useStationAction';
import type { StationActionProps } from '../stationActionProps';

const schema = z.object({ callsign: callsignRule });

interface PreviousCallsignDialogProps extends StationActionProps {
  onClose: () => void;
}

/** For a new callsign that the FCC's data doesn't connect with the old one (spec A2.7 AC14). */
export function PreviousCallsignDialog({ station, onDone, onClose }: PreviousCallsignDialogProps) {
  const form = useSchemaForm(schema, { callsign: '' });
  const { mutateAsync, recentLoginDialog } = useStationAction((callsign: string) =>
    enterPreviousCallsign({
      path: { id: Number(station.id) },
      body: { callsign, version: station.version },
    }),
  );

  async function link({ callsign }: z.infer<typeof schema>) {
    if (!(await mutateAsync(callsign))) return;
    onDone(`${station.callsign} has replaced ${callsign.toUpperCase()}.`);
  }

  return (
    <>
      <Dialog
        title="Enter the previous callsign"
        description={`Only if ${station.callsign} belongs to the same person or club. The Station with the old callsign is deactivated for good, and its sign-ins end. Its history leads to ${station.callsign}. This can't be undone.`}
        isOpen
        onClose={onClose}
      >
        <Form form={form} onSubmit={link} submitLabel="Link the old Station">
          <CallsignField label="Previous callsign" />
        </Form>
      </Dialog>
      <RecentLoginDialog {...recentLoginDialog} />
    </>
  );
}
