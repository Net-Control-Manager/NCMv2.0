import { useRef, useState } from 'react';
import type { GroupResponse } from '../../../api';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { ProblemMessage } from '../../../components/ProblemMessage';
import type { ShownManager } from '../../../lib/groupEndpoints';
import { useGroupManagers } from '../hooks/useGroupManagers';
import { useManagerInvitations } from '../hooks/useManagerInvitations';
import { useRemoveManager } from '../hooks/useRemoveManager';
import { ManagerItem } from './ManagerItem';
import { RemoveManagerDialog } from './RemoveManagerDialog';
import { RowList } from './RowList';

export function ManagerList({ group }: { group: GroupResponse }) {
  const { data: managers, error: loadingError } = useGroupManagers(group.id);
  const { data: invitations = [] } = useManagerInvitations(group.id);
  const { remove, success, error, isPending } = useRemoveManager(group);
  const [asked, setAsked] = useState<ShownManager>();
  const outcomeRef = useRef<HTMLDivElement>(null);

  function closeQuestion() {
    setAsked(undefined);
  }

  return (
    <>
      <ActionOutcome ref={outcomeRef} error={error}>
        {success}
        {success &&
          invitations.length > 0 &&
          ' Look at the open invitations too: those that they sent still work.'}
      </ActionOutcome>
      {!managers && (loadingError ? <ProblemMessage error={loadingError} /> : <p>Loading…</p>)}
      {managers?.length === 0 && <p>This Group has no manager.</p>}
      {!!managers?.length && (
        <RowList label="Group Managers">
          {managers.map((manager) => (
            <ManagerItem
              key={manager.id}
              manager={manager}
              isOnlyOne={managers.length === 1}
              isBusy={isPending}
              onRemove={
                group.isDeleted
                  ? undefined
                  : () => {
                      setAsked(manager);
                    }
              }
            />
          ))}
        </RowList>
      )}
      <RemoveManagerDialog
        manager={asked}
        groupName={group.name}
        onClose={closeQuestion}
        onConfirm={(manager) => {
          closeQuestion();
          // The button that had the focus is gone with its row.
          remove(manager, () => outcomeRef.current?.focus());
        }}
      />
    </>
  );
}
