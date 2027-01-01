import { useId, useState } from 'react';
import type { GroupResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { SensitiveActionDialog } from '../../../components/SensitiveActionDialog';
import { useSession } from '../../../hooks/useSession';
import { useDeleteGroup } from '../hooks/useDeleteGroup';
import styles from './DeleteGroupPart.module.css';

/** Nothing is erased, and only an Admin can undo it (spec A3.3 §5.1). Say so. */
export function DeleteGroupPart({ group }: { group: GroupResponse }) {
  const [isAsking, setIsAsking] = useState(false);
  const deletion = useDeleteGroup(group);
  const isImpersonated = !!useSession().data?.impersonation;
  const textId = useId();

  return (
    <div className={styles.part}>
      <p id={textId} className={styles.text}>
        {isImpersonated
          ? "While you act as this User, you can't delete their Groups."
          : 'The Group disappears for all its managers, and its open invitations end.'}
      </p>
      <Button
        variant="danger"
        disabled={isImpersonated}
        aria-describedby={textId}
        onClick={() => {
          setIsAsking(true);
        }}
      >
        Delete this Group
      </Button>
      <SensitiveActionDialog
        title={`Delete ${group.name}?`}
        description="No manager can open the Group any more, and its open invitations end. The other managers get an email. NCM keeps the Group's data, but only an Admin can restore it."
        confirmLabel="Delete Group"
        action={deletion}
        isOpen={isAsking}
        onClose={() => {
          setIsAsking(false);
        }}
      />
    </div>
  );
}
