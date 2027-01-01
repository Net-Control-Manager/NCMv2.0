import { Button } from './Button';
import { ButtonRow } from './ButtonRow';
import { Dialog } from './Dialog';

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
export function LeaveQuestion({
  title,
  description,
  leaveLabel,
  isOpen,
  onStay,
  onLeave,
}: LeaveQuestionProps) {
  return (
    <Dialog title={title} description={description} isOpen={isOpen} onClose={onStay}>
      <ButtonRow>
        <Button variant="secondary" onClick={onStay}>
          Keep editing
        </Button>
        <Button variant="danger" onClick={onLeave}>
          {leaveLabel}
        </Button>
      </ButtonRow>
    </Dialog>
  );
}
