import { useState } from 'react';
import { useFormContext } from 'react-hook-form';
import type { RollCallResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { ErrorMessage } from '../../../components/ErrorMessage';
import { SelectField } from '../../../components/SelectField';
import { StatusMessage } from '../../../components/StatusMessage';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { useRollCalls } from '../hooks/useRollCalls';
import type { NetTemplateValues } from '../netTemplateRules';
import styles from './RollCallChoice.module.css';
import { RollCallDialog } from './RollCallDialog';

/** One of the Group's Roll Calls, a new one, or none (spec A3.4 AC6). */
export function RollCallChoice({ groupId }: { groupId: string }) {
  const { setValue, watch, formState } = useFormContext<NetTemplateValues>();
  const { data: rollCalls = [] } = useRollCalls(groupId);
  const { isOpen, open, close } = useDialogAddress('new-roll-call');
  const [created, setCreated] = useState<RollCallResponse>();
  const chosenId = watch('rollCallId');
  const isGone = !!chosenId && !rollCalls.some(({ id }) => id === chosenId);

  return (
    <div className={styles.part}>
      <div className={styles.choice}>
        <SelectField
          name="rollCallId"
          label="Roll Call (optional)"
          options={{
            '': 'No Roll Call',
            ...Object.fromEntries(rollCalls.map(({ id, name }) => [id, name])),
          }}
        />
        <Button variant="secondary" isUnavailable={formState.isSubmitting} onClick={open}>
          Create New Roll Call <span aria-hidden="true">+</span>
        </Button>
      </div>
      {isGone && (
        <ErrorMessage>
          Another manager deleted the Roll Call that was chosen here. Choose another one, or save
          without one.
        </ErrorMessage>
      )}
      <StatusMessage>
        {!isOpen && created?.id === chosenId && `The Roll Call “${created.name}” is chosen.`}
      </StatusMessage>
      <RollCallDialog
        groupId={groupId}
        isOpen={isOpen}
        hasAddress
        onSaved={(rollCall) => {
          setValue('rollCallId', rollCall.id, { shouldDirty: true });
          setCreated(rollCall);
        }}
        onClose={close}
      />
    </div>
  );
}
