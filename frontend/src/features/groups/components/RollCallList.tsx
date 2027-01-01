import { useMemo, useState } from 'react';
import { deleteRollCall, type RollCallResponse } from '../../../api';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { Button } from '../../../components/Button';
import { CompleteListTable } from '../../../components/CompleteListTable';
import { Icon } from '../../../components/Icon';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { explainConflict } from '../../../lib/problem';
import { useAskedRemoval } from '../hooks/useAskedRemoval';
import { useRollCalls } from '../hooks/useRollCalls';
import { rollCallColumns } from '../rollCallColumns';
import { DeleteRollCallDialog } from './DeleteRollCallDialog';
import { RollCallDialog } from './RollCallDialog';

interface RollCallListProps {
  groupId: string;
  /** Whether the dialog for a new one is open. Its button stands at the top of the section. */
  isCreating: boolean;
  onStopCreating: () => void;
}

/** The table of a Group's Roll Calls (spec A3.4 AC1, AC8). */
export function RollCallList({ groupId, isCreating, onStopCreating }: RollCallListProps) {
  const { data: rollCalls, error: loadingError } = useRollCalls(groupId);
  const [edited, setEdited] = useState<RollCallResponse>();
  const [savedName, setSavedName] = useState<string>();
  const { asked, ask, isPending, forgetOutcome, outcome, question } = useAskedRemoval(
    async ({ id: rollCallId, name, version }: RollCallResponse) => {
      await deleteRollCall({ path: { groupId, rollCallId }, query: { version } });
      return `The Roll Call “${name}” is deleted.`;
    },
  );
  const columns = useMemo(() => rollCallColumns(setEdited), []);
  const dialog = {
    groupId,
    onSaved: ({ name }: RollCallResponse) => {
      forgetOutcome();
      setSavedName(name);
    },
  };
  // Not behind an open dialog, where screen readers ignore it.
  const isSavedShown = savedName && !edited && !isCreating;

  return (
    <>
      <ActionOutcome
        {...outcome}
        error={explainConflict(
          outcome.error,
          "Another manager changed this Roll Call first, so it isn't deleted. Delete it again if you still want to.",
        )}
      >
        {isSavedShown ? `The Roll Call “${savedName}” is saved.` : outcome.children}
      </ActionOutcome>
      {!rollCalls && (loadingError ? <ProblemMessage error={loadingError} /> : <p>Loading…</p>)}
      {rollCalls && (
        <CompleteListTable
          label="Roll Calls"
          columns={columns}
          rows={rollCalls}
          initialSort={{ id: 'name', desc: false }}
          emptyText="There are no Roll Calls yet."
          rowActions={(rollCall) => (
            <>
              <Button
                variant="secondary"
                aria-label={`Edit ${rollCall.name}`}
                onClick={() => {
                  setEdited(rollCall);
                }}
              >
                <Icon name="pencil" />
              </Button>
              <Button
                variant="secondary"
                isBusy={isPending}
                aria-label={`Delete ${rollCall.name}`}
                onClick={() => {
                  setSavedName(undefined);
                  ask(rollCall);
                }}
              >
                Delete
              </Button>
            </>
          )}
        />
      )}
      <RollCallDialog {...dialog} isOpen={isCreating} hasAddress onClose={onStopCreating} />
      <RollCallDialog
        {...dialog}
        isOpen={!!edited}
        hasAddress={false}
        rollCall={edited}
        onClose={() => {
          setEdited(undefined);
        }}
      />
      <DeleteRollCallDialog groupId={groupId} rollCall={asked} {...question} />
    </>
  );
}
