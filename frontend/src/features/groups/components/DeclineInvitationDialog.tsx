import type { GroupInvitationResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Dialog } from '../../../components/Dialog';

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
    <Dialog
      title="Decline this invitation?"
      description={`To manage ${invitation.groupName} later, you need a new invitation.`}
      isOpen
      onClose={onClose}
    >
      <ButtonRow>
        <Button variant="secondary" onClick={onClose}>
          Cancel
        </Button>
        <Button
          variant="danger"
          onClick={() => {
            onConfirm(invitation);
          }}
        >
          Decline
        </Button>
      </ButtonRow>
    </Dialog>
  );
}
