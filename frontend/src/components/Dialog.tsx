import * as RadixDialog from '@radix-ui/react-dialog';
import { DialogWindow, type DialogWindowProps } from './DialogWindow';

interface DialogProps extends DialogWindowProps {
  isOpen: boolean;
  onClose: () => void;
}

/** Closes with its button or Escape. */
export function Dialog({ isOpen, onClose, ...windowProps }: DialogProps) {
  return (
    <RadixDialog.Root
      open={isOpen}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
    >
      <RadixDialog.Portal>
        <DialogWindow {...windowProps} />
      </RadixDialog.Portal>
    </RadixDialog.Root>
  );
}
