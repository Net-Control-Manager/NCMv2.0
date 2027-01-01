import type { AdminResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { ChangeAdminEmail } from './ChangeAdminEmail';
import { RemoveAdmin } from './RemoveAdmin';

interface AdminActionsProps {
  admin: AdminResponse;
  /** Whether this is the logged-in Admin. */
  isOwn: boolean;
  onEdit: () => void;
  onDone: (message: string) => void;
}

/** What the logged-in Admin may do with an Admin. The API checks it too (spec A2.7 AC28). */
export function AdminActions({ admin, isOwn, onEdit, onDone }: AdminActionsProps) {
  if (admin.isOwner && !isOwn) return 'Only the owner can change this.';
  return (
    <>
      <Button variant="secondary" aria-label={`Edit ${admin.email}`} onClick={onEdit}>
        Edit
      </Button>
      {admin.isSetupComplete && <ChangeAdminEmail admin={admin} onDone={onDone} />}
      {!admin.isOwner && <RemoveAdmin admin={admin} />}
    </>
  );
}
