import { LeaveQuestion } from '../../../components/LeaveQuestion';
import { useStayOnPage } from '../../../hooks/useStayOnPage';

/** Asks before unsaved changes are lost. */
export function LeaveEditorDialog({ isChanged }: { isChanged: boolean }) {
  const blocker = useStayOnPage(() => isChanged);

  return (
    <LeaveQuestion
      title="Leave without saving?"
      description="Your changes to this email aren't saved. They are lost if you leave this page."
      leaveLabel="Leave without saving"
      isOpen={blocker.state === 'blocked'}
      onStay={() => blocker.reset?.()}
      onLeave={() => blocker.proceed?.()}
    />
  );
}
