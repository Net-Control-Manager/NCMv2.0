import { changeRollCall, createRollCall, type RollCallResponse } from '../../../api';
import { TextField } from '../../../components/TextField';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useEntrySave } from '../hooks/useEntrySave';
import { rollCallsQuery, useRollCalls } from '../hooks/useRollCalls';
import { rollCallSchema, type RollCallValues } from '../rollCallRules';
import { CallsignList } from './CallsignList';
import { type EntryDialogProps, EntryFormDialog } from './EntryFormDialog';

interface RollCallEditorProps extends Omit<EntryDialogProps<RollCallResponse>, 'entry'> {
  groupId: string;
  rollCall?: RollCallResponse;
}

/** `RollCallDialog` while it is open. */
export function RollCallEditor({ groupId, rollCall, ...dialog }: RollCallEditorProps) {
  // Keeps the list loaded, so that after a conflict it has what is saved now.
  useRollCalls(groupId);
  const form = useSchemaForm(rollCallSchema, {
    name: rollCall?.name ?? '',
    callsigns: rollCall?.callsigns ?? [],
    newCallsign: '',
  });
  const { save, isNew } = useEntrySave({
    kindName: 'Roll Call',
    entry: rollCall,
    listKey: rollCallsQuery(useGroupAccess(), groupId).queryKey,
    send: async ({ name, callsigns }: RollCallValues, base) => {
      const body = { name, callsigns };
      const { data } = base
        ? await changeRollCall({
            path: { groupId, rollCallId: base.id },
            query: { version: base.version },
            body,
          })
        : await createRollCall({ path: { groupId }, body });
      return data;
    },
    describeSaved: ({ name, callsigns }) =>
      `Saved now: “${name}” with ${callsigns.join(', ') || 'no callsigns'}.`,
  });

  return (
    <EntryFormDialog
      {...dialog}
      kindName="Roll Call"
      description="A list of callsigns in the order in which you call them."
      isNew={isNew}
      form={form}
      save={save}
    >
      <TextField name="name" label="Roll Call name" autoComplete="off" />
      <CallsignList />
    </EntryFormDialog>
  );
}
