import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Dialog } from '../../../components/Dialog';
import type { DialogName } from '../../../hooks/dialogNames';
import { useDialogAddress } from '../../../hooks/useDialogAddress';

interface ComingLaterDialogProps {
  name: DialogName;
  title: string;
}

/** A dialog that isn't built yet. */
export function ComingLaterDialog({ name, title }: ComingLaterDialogProps) {
  const { isOpen, close } = useDialogAddress(name);

  return (
    <Dialog isOpen={isOpen} onClose={close} title={title} description="Coming later">
      <ButtonRow>
        <Button variant="secondary" onClick={close}>
          Close
        </Button>
      </ButtonRow>
    </Dialog>
  );
}
