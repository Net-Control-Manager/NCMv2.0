import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Dialog } from '../../../components/Dialog';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import type { useSensitiveAction } from '../../../hooks/useSensitiveAction';

interface SensitiveActionDialogProps {
  title: string;
  /** What will really happen. */
  description: string;
  confirmLabel: string;
  action: ReturnType<typeof useSensitiveAction<void>>;
  isOpen: boolean;
  onClose: () => void;
}

/** Asks whether the User is sure, and does it after they confirm. */
export function SensitiveActionDialog({
  title,
  description,
  confirmLabel,
  action,
  isOpen,
  onClose,
}: SensitiveActionDialogProps) {
  const { mutate, isPending, error, reset, recentLoginDialog } = action;

  function close() {
    if (isPending) return;
    reset();
    onClose();
  }

  return (
    <>
      <Dialog title={title} description={description} isOpen={isOpen} onClose={close}>
        {error && <ProblemMessage error={error} />}
        <ButtonRow>
          <Button variant="secondary" isBusy={isPending} onClick={close}>
            Cancel
          </Button>
          <Button
            variant="danger"
            isBusy={isPending}
            onClick={() => {
              mutate(undefined, {
                onSuccess: (isDone) => {
                  if (isDone) onClose();
                },
              });
            }}
          >
            {confirmLabel}
          </Button>
        </ButtonRow>
      </Dialog>
      <RecentLoginDialog {...recentLoginDialog} />
    </>
  );
}
