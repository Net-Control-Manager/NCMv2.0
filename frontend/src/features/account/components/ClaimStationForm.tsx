import { useState } from 'react';
import { z } from 'zod';
import { CallsignField } from '../../../components/CallsignField';
import { Form } from '../../../components/Form';
import { StatusMessage } from '../../../components/StatusMessage';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { callsignRule } from '../../../lib/formRules';
import { ClaimStationDialog } from './ClaimStationDialog';

const schema = z.object({ callsign: callsignRule });

export function ClaimStationForm() {
  const form = useSchemaForm(schema, { callsign: '' });
  const [askedCallsign, setAskedCallsign] = useState<string>();
  const [claimedCallsign, setClaimedCallsign] = useState<string>();

  return (
    <>
      <StatusMessage>
        {claimedCallsign && `${claimedCallsign} is connected to your account.`}
      </StatusMessage>
      <Form
        form={form}
        onSubmit={({ callsign }) => {
          setClaimedCallsign(undefined);
          setAskedCallsign(callsign.toUpperCase());
          return Promise.resolve();
        }}
        submitLabel="Continue"
      >
        <CallsignField label="Your FCC callsign" />
      </Form>
      {askedCallsign && (
        <ClaimStationDialog
          callsign={askedCallsign}
          onClaimed={(station) => {
            setAskedCallsign(undefined);
            setClaimedCallsign(station.callsign);
            form.reset();
          }}
          onClose={() => {
            setAskedCallsign(undefined);
          }}
        />
      )}
    </>
  );
}
