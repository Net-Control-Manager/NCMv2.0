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
  const removal = useGroupChange((version: string) =>
    removeGroupLogo({ path: { groupId }, query: { version } }),
  );
  /** The version of the logo that the question is about. The page may load another one meanwhile. */
  const [askedVersion, setAskedVersion] = useState<string>();
  const outcomeRef = useRef<HTMLDivElement>(null);

  function closeQuestion() {
    setAskedVersion(undefined);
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
              setAskedVersion(logoVersion);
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
        isOpen={!!askedVersion}
        onClose={closeQuestion}
        onConfirm={() => {
          closeQuestion();
          if (!askedVersion) return;
          // The button that had the focus is gone with the logo.
          removal.mutate(askedVersion, { onSettled: () => outcomeRef.current?.focus() });
        }}
      />
    </div>
  );
}
