import { Dialog } from '../../../components/Dialog';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { CloseNetConfirmation } from './CloseNetConfirmation';

export function CloseNetDialog() {
  const { isOpen, close } = useDialogAddress('close');

  return (
    <Dialog
      isOpen={isOpen}
      onClose={close}
      title="Close This Net?"
      description="Closing this net will prevent changes and station updates. The net can be reopened at any time."
      warningIcon="close"
    >
      <CloseNetConfirmation onCancel={close} />
    </Dialog>
  );
}
