import { useRef, useState } from 'react';
import { type GroupResponse, removeGroupLogo } from '../../../api';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { Button } from '../../../components/Button';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { explainConflict } from '../../../lib/problem';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { GroupLogo } from './GroupLogo';
import styles from './GroupLogoPart.module.css';
import { GroupLogoForm } from './GroupLogoForm';

export function GroupLogoPart({ group }: { group: GroupResponse }) {
  const { id: groupId, logoVersion } = group;
  const removal = useGroupChange(() =>
    removeGroupLogo({ path: { groupId }, query: { version: logoVersion ?? '' } }),
  );
  const [isAsking, setIsAsking] = useState(false);
  const outcomeRef = useRef<HTMLDivElement>(null);

  function closeQuestion() {
    setIsAsking(false);
  }

  return (
    <div className={styles.part}>
      <ActionOutcome
        ref={outcomeRef}
        error={explainConflict(
          removal.error,
          'Another manager changed the logo first. It was not removed.',
        )}
      >
        {removal.isSuccess && !logoVersion && 'The logo is removed.'}
      </ActionOutcome>
      <div className={styles.current}>
        <GroupLogo group={group} />
        {logoVersion ? (
          <Button
            variant="secondary"
            isBusy={removal.isPending}
            onClick={() => {
              setIsAsking(true);
            }}
          >
            Remove logo
          </Button>
        ) : (
          'The Group has no logo.'
        )}
      </div>
      <GroupLogoForm group={group} />
      <ConfirmDialog
        title="Remove the logo?"
        description="The Group then has no logo until a manager uploads a new one."
        confirmLabel="Remove logo"
        isOpen={isAsking}
        onClose={closeQuestion}
        onConfirm={() => {
          closeQuestion();
          // The button that had the focus is gone with the logo.
          removal.mutate(undefined, { onSettled: () => outcomeRef.current?.focus() });
        }}
      />
    </div>
  );
}
