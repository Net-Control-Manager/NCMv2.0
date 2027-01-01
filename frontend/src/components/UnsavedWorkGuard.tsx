import { type ReactNode, useCallback, useMemo, useRef } from 'react';
import { useStayOnPage } from '../hooks/useStayOnPage';
import { UnsavedWorkContext } from '../hooks/useUnsavedWork';
import { LeaveQuestion } from './LeaveQuestion';

interface UnsavedWorkGuardProps {
  /** Whether a path belongs to this page, such as another section. Going there loses nothing. */
  isSamePage: (path: string) => boolean;
  children: ReactNode;
}

/**
 * Asks before someone leaves a page with unsaved changes in any of its parts, which use
 * `useUnsavedWork`. One for the whole page, because the router knows only one question at a time.
 */
export function UnsavedWorkGuard({ isSamePage, children }: UnsavedWorkGuardProps) {
  const unsavedParts = useRef(new Set<string>());
  const wouldBeLost = useCallback(
    (nextPath?: string) => unsavedParts.current.size > 0 && !(nextPath && isSamePage(nextPath)),
    [isSamePage],
  );
  const blocker = useStayOnPage(wouldBeLost);

  const mark = useCallback((id: string, isUnsaved: boolean) => {
    if (isUnsaved) unsavedParts.current.add(id);
    else unsavedParts.current.delete(id);
  }, []);
  const forgetAll = useCallback(() => {
    unsavedParts.current.clear();
  }, []);
  const unsavedWork = useMemo(
    () => ({ mark, wouldBeLost, forgetAll }),
    [mark, wouldBeLost, forgetAll],
  );

  return (
    <UnsavedWorkContext value={unsavedWork}>
      {children}
      <LeaveQuestion
        title="Leave without saving?"
        description="Something you entered on this page isn't saved. It is lost if you leave."
        leaveLabel="Leave without saving"
        isOpen={blocker.state === 'blocked'}
        onStay={() => blocker.reset?.()}
        onLeave={() => blocker.proceed?.()}
      />
    </UnsavedWorkContext>
  );
}
