import type { GroupInvitationResponse } from '../../../api';
import { ConfirmDialog } from '../../../components/ConfirmDialog';

interface DeclineInvitationDialogProps {
  /** Undefined while the dialog is closed. */
  invitation: GroupInvitationResponse | undefined;
  onClose: () => void;
  onConfirm: (invitation: GroupInvitationResponse) => void;
}

export function DeclineInvitationDialog({
  invitation,
  onClose,
  onConfirm,
}: DeclineInvitationDialogProps) {
  if (!invitation) return null;
  return (
    <ConfirmDialog
      title="Decline this invitation?"
      description={`To manage ${invitation.groupName} later, you need a new invitation.`}
      confirmLabel="Decline"
      isOpen
      onClose={onClose}
      onConfirm={() => {
        onConfirm(invitation);
      }}
    />
  );
}
