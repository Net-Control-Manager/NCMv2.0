import { useRef, useState } from 'react';
import { useStayOnPage } from './useStayOnPage';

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
 */
export function useCloseQuestion({ isChanged, isBusy, onClose }: CloseQuestionOptions) {
  const [isAsked, setIsAsked] = useState(false);
  const mayClose = useRef(false);
  const blocker = useStayOnPage(() => isChanged && !mayClose.current);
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

  function stay() {
    setIsAsked(false);
    if (isLeaving) blocker.reset();
  }

  function leave() {
    if (isLeaving) blocker.proceed();
    else closeNow();
  }

  const isOpen = (isAsked || isLeaving) && isChanged && !isBusy;
  return { isOpen, requestClose, closeNow, stay, leave };
}
