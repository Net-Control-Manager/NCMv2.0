import { useId } from 'react';
import { FormProvider, useForm, useWatch } from 'react-hook-form';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { StatusMessage } from '../../../components/StatusMessage';
import { TextField } from '../../../components/TextField';
import { isOwnCallsign } from '../closeNetRule';
import { SAMPLE_OWN_CALLSIGN } from '../sampleNet';
import styles from './CloseNetConfirmation.module.css';

/** Exists only while the dialog is open, so it forgets what was typed. */
export function CloseNetConfirmation({ onCancel }: { onCancel: () => void }) {
  const form = useForm({ defaultValues: { callsign: '' } });
  const typedCallsign = useWatch({ control: form.control, name: 'callsign' });
  const reasonId = useId();

  return (
    <FormProvider {...form}>
      <div className={styles.confirmation}>
        <TextField
          name="callsign"
          label="Type your callsign to confirm you want to close this net."
          hint={`In this sample net, your callsign is ${SAMPLE_OWN_CALLSIGN}.`}
          placeholder="Type your callsign to close this net"
          isCentered
          autoComplete="off"
          autoCorrect="off"
          spellCheck={false}
        />
        <div id={reasonId}>
          <StatusMessage>
            {isOwnCallsign(typedCallsign, SAMPLE_OWN_CALLSIGN)
              ? 'The callsign is right, but this net is made up and can’t be closed.'
              : 'CLOSE NET needs your callsign.'}
          </StatusMessage>
        </div>
        <ButtonRow>
          <Button variant="secondary" onClick={onCancel}>
            Cancel
          </Button>
          {/* M.A4 enables it with the right callsign. */}
          <Button variant="danger" disabled aria-describedby={reasonId}>
            CLOSE NET
          </Button>
        </ButtonRow>
      </div>
    </FormProvider>
  );
}
