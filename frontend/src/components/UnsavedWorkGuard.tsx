import { type ReactNode, useCallback, useMemo, useRef, useState } from 'react';
import { useStayOnPage } from '../hooks/useStayOnPage';
import { type IsStopping, UnsavedWorkContext } from '../hooks/useUnsavedWork';
import { LeaveQuestion } from './LeaveQuestion';

interface UnsavedWorkGuardProps {
  /** Whether a path belongs to this page, such as another section. Going there loses nothing. */
  isSamePage: (path: string) => boolean;
  children: ReactNode;
}

/**
 * Asks before someone leaves a page with unsaved changes in any of its parts, which use
 * `useUnsavedWork`, or in an open dialog, which uses `useCloseQuestion`. It has the only blocker of
 * the page, because the router supports only one, and it always asks the dialog first.
 */
export function UnsavedWorkGuard({ isSamePage, children }: UnsavedWorkGuardProps) {
  const unsavedParts = useRef(new Set<string>());
  const openDialog = useRef<IsStopping>(undefined);
  const [isDialogAsked, setIsDialogAsked] = useState(false);
  const wouldBeLost = useCallback(
    (nextPath?: string) => unsavedParts.current.size > 0 && !(nextPath && isSamePage(nextPath)),
    [isSamePage],
  );
  const blocker = useStayOnPage((nextPath) => {
    const isStoppedByDialog = !!openDialog.current?.(nextPath);
    setIsDialogAsked(isStoppedByDialog);
    return isStoppedByDialog || wouldBeLost(nextPath);
  });
  const dialogBlocker = isDialogAsked ? blocker : undefined;

  const mark = useCallback((id: string, isUnsaved: boolean) => {
    if (isUnsaved) unsavedParts.current.add(id);
    else unsavedParts.current.delete(id);
  }, []);
  const forgetAll = useCallback(() => {
    unsavedParts.current.clear();
  }, []);
  const putDialogFirst = useCallback((isStopping: IsStopping) => {
    if (openDialog.current) throw new Error('Another open dialog has a question already');
    openDialog.current = isStopping;
    return () => {
      openDialog.current = undefined;
    };
  }, []);
  const unsavedWork = useMemo(
    () => ({ mark, wouldBeLost, forgetAll, putDialogFirst, dialogBlocker }),
    [mark, wouldBeLost, forgetAll, putDialogFirst, dialogBlocker],
  );

  return (
    <UnsavedWorkContext value={unsavedWork}>
      {children}
      <LeaveQuestion
        title="Leave without saving?"
        description="Something you entered on this page isn't saved. It is lost if you leave."
        leaveLabel="Leave without saving"
        isOpen={blocker.state === 'blocked' && !isDialogAsked}
        onStay={() => blocker.reset?.()}
        onLeave={() => blocker.proceed?.()}
      />
    </UnsavedWorkContext>
  );
}
