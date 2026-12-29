import { solveSystemError } from '../../../api';
import { SensitiveActionDialog } from '../../../components/SensitiveActionDialog';
import { useAdminAction } from '../../../hooks/useAdminAction';
import { SYSTEM_ERRORS_QUERY_KEY } from '../../../hooks/useSystemErrors';

interface SolveErrorDialogProps {
  /** Undefined while the dialog is closed. */
  id: number | undefined;
  onClose: () => void;
}

export function SolveErrorDialog({ id, onClose }: SolveErrorDialogProps) {
  const solve = useAdminAction(
    () => (id === undefined ? Promise.resolve({}) : solveSystemError({ path: { id } })),
    SYSTEM_ERRORS_QUERY_KEY,
  );

  return (
    <SensitiveActionDialog
      title="Mark this error as solved?"
      description="It leaves the open errors. If it happens again, it is open again."
      confirmLabel="Mark as solved"
      action={solve}
      isOpen={id !== undefined}
      onClose={onClose}
    />
  );
}
