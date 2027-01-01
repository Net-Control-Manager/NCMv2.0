import type { RollCallResponse } from '../../../api';
import { RollCallEditor } from './RollCallEditor';

interface RollCallDialogProps {
  groupId: string;
  isOpen: boolean;
  /** Whether it is open because of its address (`useDialogAddress`). */
  hasAddress: boolean;
  /** The one to change, as it is when the dialog opens. Without it, a new one is created. */
  rollCall?: RollCallResponse;
  /** With what is saved. The dialog then closes itself. */
  onSaved?: (rollCall: RollCallResponse) => void;
  onClose: () => void;
}

/** Creates or changes a Roll Call, on any page of a Group (spec A3.4 §3.3). */
export function RollCallDialog({ isOpen, ...editorProps }: RollCallDialogProps) {
  return isOpen && <RollCallEditor {...editorProps} />;
}
