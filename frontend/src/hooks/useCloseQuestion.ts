import { useEffect, useRef, useState } from 'react';
import { useUnsavedWorkOfPage } from './useUnsavedWork';

interface CloseQuestionOptions {
  /** Whether closing would lose something. */
  isChanged: boolean;
  /** While the dialog saves, it stays open and asks nothing. */
  isBusy: boolean;
  /**
   * Whether the dialog is open because of its address (`useDialogAddress`). Then going back closes
   * it by itself. Otherwise the Back button closes only the dialog, and the page stays.
   */
  hasAddress: boolean;
  onClose: () => void;
}

/**
 * Asks before a dialog closes and loses what someone typed: for its own button, Escape, the Back
 * button and links. Use it in a component that exists only while the dialog is open, below the
 * `UnsavedWorkGuard` of the page. If the page has unsaved work too, leaving closes only the dialog.
 */
export function useCloseQuestion({ isChanged, isBusy, hasAddress, onClose }: CloseQuestionOptions) {
  const [isAsked, setIsAsked] = useState(false);
  const isClosing = useRef(false);
  const { putDialogFirst, dialogBlocker, wouldBeLost } = useUnsavedWorkOfPage();
  const isLeaving = dialogBlocker?.state === 'blocked';

  useEffect(
    () =>
      putDialogFirst((nextPath) => {
        if (isClosing.current) return false;
        return isChanged || isBusy || (!hasAddress && nextPath !== undefined);
      }),
    [putDialogFirst, isChanged, isBusy, hasAddress],
  );

  /** Closing a dialog with an address is a step back, which must not be stopped any more. */
  function closeNow() {
    isClosing.current = true;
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
    dialogBlocker?.reset?.();
    closeNow();
  }

  useEffect(() => {
    if (!isLeaving) return;
    if (isBusy) dialogBlocker.reset();
    else if (!isChanged) closeOnlyDialog();
  });

  function stay() {
    setIsAsked(false);
    dialogBlocker?.reset?.();
  }

  function leave() {
    const canLeavePage = isLeaving && hasAddress && !wouldBeLost(dialogBlocker.location.pathname);
    if (canLeavePage) dialogBlocker.proceed();
    else closeOnlyDialog();
  }

  const isOpen = (isAsked || isLeaving) && isChanged && !isBusy;
  return { isOpen, requestClose, closeNow, stay, leave };
}
