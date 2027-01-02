import { useRef, useState } from 'react';
import { type GroupResponse, restoreGroup } from '../../../api';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { Button } from '../../../components/Button';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { useGroupManagers } from '../hooks/useGroupManagers';
import { describeRestored } from '../restoredGroup';
import styles from './AdminGroupState.module.css';

/** Says what an Admin can do with this Group now, and restores a deleted one (spec A3.7 AC4). */
export function AdminGroupState({ group }: { group: GroupResponse }) {
  const { id: groupId, name, isDeleted } = group;
  const { data: managers } = useGroupManagers(groupId);
  const [isAsking, setIsAsking] = useState(false);
  const outcomeRef = useRef<HTMLDivElement>(null);
  const { mutate, error, isSuccess, isPending } = useGroupChange(() =>
    restoreGroup({ path: { groupId } }),
  );

  function closeQuestion() {
    setIsAsking(false);
  }

  return (
    <div>
      <ActionOutcome ref={outcomeRef} error={error}>
        {isSuccess && !isDeleted && describeRestored(name, managers)}
      </ActionOutcome>
      {isDeleted ? (
        <div className={styles.deleted}>
          <p className={styles.text}>
            <strong>This Group is deleted.</strong> Its managers can&apos;t open it, and nothing can
            be changed here until you restore it.
          </p>
          <Button
            isBusy={isPending}
            onClick={() => {
              setIsAsking(true);
            }}
          >
            Restore this Group
          </Button>
        </div>
      ) : (
        <p className={styles.text}>
          You can change the name, callsign, Group Type, frequencies and managers of this Group. You
          can only look at the rest.
        </p>
      )}
      <ConfirmDialog
        title={`Restore ${name}?`}
        description="Its managers can open it again, with everything it had. Invitations that were open when it was deleted don't come back. NCM doesn't tell the managers by email."
        confirmLabel="Restore Group"
        isOpen={isAsking}
        onClose={closeQuestion}
        onConfirm={() => {
          closeQuestion();
          // The button that had the focus is gone with the notice.
          mutate(undefined, { onSettled: () => outcomeRef.current?.focus() });
        }}
      />
    </div>
  );
}
