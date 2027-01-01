import { useContext, useEffect, useRef, useState } from 'react';
import { useStayOnPage } from './useStayOnPage';
import { UnsavedWorkContext } from './useUnsavedWork';

interface CloseQuestionOptions {
  /** Whether closing would lose something. */
  isChanged: boolean;
  /** While the dialog saves, it stays open and asks nothing. */
  isBusy: boolean;
  onClose: () => void;
}

/**
 * Asks before a dialog closes and loses what someone typed: for its own button, Escape, the Back
 * button and links. Use it in a component that exists only while the dialog is open.
 *
 * The router knows only one question at a time, and this one replaces the question of an
 * `UnsavedWorkGuard` around it. So if the page has unsaved work too, Back closes only the dialog.
 */
export function useCloseQuestion({ isChanged, isBusy, onClose }: CloseQuestionOptions) {
  const [isAsked, setIsAsked] = useState(false);
  const mayClose = useRef(false);
  const page = useContext(UnsavedWorkContext);
  const blocker = useStayOnPage(
    (nextPath) => !mayClose.current && (isChanged || !!page?.wouldBeLost(nextPath)),
  );
  const isLeaving = blocker.state === 'blocked';

  /** Closing a dialog with an address is a step back, which must not be stopped any more. */
  function closeNow() {
    mayClose.current = true;
    onClose();
  }

  /** For everything that closes the dialog. */
  function requestClose() {
    if (isBusy) return;
    if (isChanged) setIsAsked(true);
    else closeNow();
  }

  /** Stays on the page. */
  function closeOnlyDialog() {
    blocker.reset?.();
    closeNow();
  }

  useEffect(() => {
    if (isLeaving && !isChanged && !isBusy) closeOnlyDialog();
  });

  function stay() {
    setIsAsked(false);
    if (isLeaving) blocker.reset();
  }

  function leave() {
    if (isLeaving && !page?.wouldBeLost(blocker.location.pathname)) blocker.proceed();
    else closeOnlyDialog();
  }

  const isOpen = (isAsked || isLeaving) && isChanged && !isBusy;
  return { isOpen, requestClose, closeNow, stay, leave };
}
