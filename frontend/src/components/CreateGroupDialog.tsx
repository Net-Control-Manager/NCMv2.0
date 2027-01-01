import type { CreatedGroup } from '../hooks/useCreateGroup';
import { NewGroupDialog } from './NewGroupDialog';

interface CreateGroupDialogProps {
  isOpen: boolean;
  /** Whether it is open because of its address (`useDialogAddress`). */
  hasAddress: boolean;
  /**
   * As soon as the Group exists. The dialog may then still add its logo and managers, and say what
   * failed, so close it only in `onClose`.
   */
  onCreated: (group: CreatedGroup) => void;
  onClose: () => void;
}

/**
 * Creates a Group with all its information, on any page with an `UnsavedWorkGuard` (spec A3.2 AC4).
 */
export function CreateGroupDialog({ isOpen, ...dialogProps }: CreateGroupDialogProps) {
  return isOpen && <NewGroupDialog {...dialogProps} />;
}
