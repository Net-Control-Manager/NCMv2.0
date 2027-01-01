import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Dialog } from '../../../components/Dialog';
import { useStayOnPage } from '../../../hooks/useStayOnPage';

/** Asks before unsaved changes are lost. */
export function LeaveEditorDialog({ isChanged }: { isChanged: boolean }) {
  const blocker = useStayOnPage(isChanged);

  return (
    <Dialog
      title="Leave without saving?"
      description="Your changes to this email aren't saved. They are lost if you leave this page."
      isOpen={blocker.state === 'blocked'}
      onClose={() => blocker.reset?.()}
    >
      <ButtonRow>
        <Button variant="secondary" onClick={() => blocker.reset?.()}>
          Keep editing
        </Button>
        <Button variant="danger" onClick={() => blocker.proceed?.()}>
          Leave without saving
        </Button>
      </ButtonRow>
    </Dialog>
  );
}
