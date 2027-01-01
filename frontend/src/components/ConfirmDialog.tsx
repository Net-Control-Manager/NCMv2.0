import { Button } from './Button';
import { ButtonRow } from './ButtonRow';
import { Dialog } from './Dialog';

interface ConfirmDialogProps {
  title: string;
  /** What will really happen. */
  description: string;
  confirmLabel: string;
  cancelLabel?: string;
  isOpen: boolean;
  onClose: () => void;
  onConfirm: () => void;
}

/**
 * Only asks whether the visitor is sure. For an action that may need a recent login, or that fails
 * inside the dialog, use `SensitiveActionDialog`.
 */
export function ConfirmDialog({
  confirmLabel,
  cancelLabel = 'Cancel',
  onConfirm,
  ...dialogProps
}: ConfirmDialogProps) {
  return (
    <Dialog {...dialogProps}>
      <ButtonRow>
        <Button variant="secondary" onClick={dialogProps.onClose}>
          {cancelLabel}
        </Button>
        <Button variant="danger" onClick={onConfirm}>
          {confirmLabel}
        </Button>
      </ButtonRow>
    </Dialog>
  );
}
