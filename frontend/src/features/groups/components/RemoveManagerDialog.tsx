import type { GroupManagerResponse } from '../../../api';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { managerName } from '../managerName';

interface RemoveManagerDialogProps {
  /** Undefined while the dialog is closed. */
  manager: GroupManagerResponse | undefined;
  groupName: string;
  onClose: () => void;
  onConfirm: (manager: GroupManagerResponse) => void;
}

/** For others, and for leaving the Group. */
export function RemoveManagerDialog({
  manager,
  groupName,
  onClose,
  onConfirm,
}: RemoveManagerDialogProps) {
  if (!manager) return null;
  const texts = manager.isYou
    ? {
        title: 'Leave this Group?',
        description: `You can't open ${groupName} any more. To manage it again, another manager must add you.`,
        confirmLabel: 'Leave Group',
      }
    : {
        title: `Remove ${managerName(manager)}?`,
        description: `They can't open ${groupName} any more. You can add them again later.`,
        confirmLabel: 'Remove manager',
      };
  return (
    <ConfirmDialog
      {...texts}
      isOpen
      onClose={onClose}
      onConfirm={() => {
        onConfirm(manager);
      }}
    />
  );
}
