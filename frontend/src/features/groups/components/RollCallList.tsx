import { deleteRollCall, type RollCallResponse } from '../../../api';
import { useNetTemplates } from '../hooks/useNetTemplates';
import { useRollCalls } from '../hooks/useRollCalls';
import { rollCallColumns } from '../rollCallColumns';
import { EntryList } from './EntryList';
import { RollCallEditor } from './RollCallEditor';

interface RollCallListProps {
  groupId: string;
  isCreating: boolean;
  onStopCreating: () => void;
}

/** The table of a Group's Roll Calls (spec A3.4 AC1, AC8). */
export function RollCallList({ groupId, ...creating }: RollCallListProps) {
  const { data: netTemplates = [] } = useNetTemplates(groupId);

  /** Says which Net Templates lose their Roll Call (spec A3.4 AC8). */
  function describeRemoval({ id, name }: RollCallResponse) {
    const usedBy = netTemplates
      .filter(({ rollCallId }) => rollCallId === id)
      .map((netTemplate) => `“${netTemplate.name}”`)
      .join(', ');
    return (
      `You can't bring “${name}” back. Net Templates that use it then have no Roll Call.` +
      (usedBy && ` These use it now: ${usedBy}.`)
    );
  }

  return (
    <EntryList
      {...creating}
      kindName="Roll Call"
      list={useRollCalls(groupId)}
      columnsFor={rollCallColumns}
      remove={({ id: rollCallId, version }) =>
        deleteRollCall({ path: { groupId, rollCallId }, query: { version } })
      }
      describeRemoval={describeRemoval}
      dialogFor={({ entry, ...dialog }) => (
        <RollCallEditor {...dialog} groupId={groupId} rollCall={entry} />
      )}
    />
  );
}
