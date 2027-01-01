import type { RollCallResponse } from '../../../api';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { useNetTemplates } from '../hooks/useNetTemplates';

interface DeleteRollCallDialogProps {
  groupId: string;
  /** Undefined while the dialog is closed. */
  rollCall: RollCallResponse | undefined;
  isOpen: boolean;
  onClose: () => void;
  onConfirm: () => void;
}

/** Says which Net Templates lose their Roll Call (spec A3.4 AC8). */
export function DeleteRollCallDialog({ groupId, rollCall, ...dialog }: DeleteRollCallDialogProps) {
  const { data: netTemplates = [] } = useNetTemplates(groupId);
  const usedBy = netTemplates
    .filter(({ rollCallId }) => !!rollCall && rollCallId === rollCall.id)
    .map(({ name }) => `“${name}”`)
    .join(', ');

  return (
    <ConfirmDialog
      title="Delete this Roll Call?"
      description={
        `You can't bring “${rollCall?.name ?? ''}” back. Net Templates that use it then have no Roll Call.` +
        (usedBy && ` These use it now: ${usedBy}.`)
      }
      confirmLabel="Delete Roll Call"
      {...dialog}
    />
  );
}
