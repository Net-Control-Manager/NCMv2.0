import { ConfirmDialog } from './ConfirmDialog';

interface LeaveQuestionProps {
  title: string;
  /** What would be lost. */
  description: string;
  leaveLabel: string;
  isOpen: boolean;
  onStay: () => void;
  onLeave: () => void;
}

/** Asks before unsaved changes are lost. */
export function LeaveQuestion({ leaveLabel, onStay, onLeave, ...question }: LeaveQuestionProps) {
  return (
    <ConfirmDialog
      {...question}
      cancelLabel="Keep editing"
      confirmLabel={leaveLabel}
      onClose={onStay}
      onConfirm={onLeave}
    />
  );
}
