import { useEffect, useRef } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { DIALOG_NAMES, type DialogName } from './dialogNames';

/** Marks the history entry that NCM added for a dialog. It is not in the address itself. */
interface DialogState {
  openedDialog?: DialogName;
}

/**
 * A dialog with its own address: `useDialogAddress('announce')` is open while the address has
 * `?announce`. The rest of the address, such as `#timeline`, stays as it is. Use only names and
 * never values there, because nginx logs them. If the address names several dialogs, only the first
 * is open.
 */
export function useDialogAddress(name: DialogName) {
  const location = useLocation();
  const { key, search, hash } = location;
  const state = location.state as DialogState | null;
  const navigate = useNavigate();
  const isGoingBack = useRef(false);

  useEffect(() => {
    isGoingBack.current = false;
  }, [key]);

  // Not `URLSearchParams`, which would write `?announce=`.
  const names = search.slice(1).split('&').filter(Boolean);
  const isOpen = names.find((other) => DIALOG_NAMES.some((dialog) => dialog === other)) === name;

  /** Adds a history entry, so Back closes the dialog. */
  function open() {
    if (isOpen) return;
    void navigate(
      { search: [...names, name].join('&'), hash },
      { state: { ...state, openedDialog: name } },
    );
  }

  /** Takes the name out of the address, in the same history entry. */
  function removeFromAddress() {
    if (!isOpen) return;
    const otherNames = names.filter((other) => other !== name).join('&');
    void navigate({ search: otherNames, hash }, { replace: true, state });
  }

  /** Goes back if NCM opened the dialog, so the history has no extra entry. */
  function close() {
    if (!isOpen || isGoingBack.current) return;
    if (state?.openedDialog !== name) {
      removeFromAddress();
      return;
    }
    // Going back takes a moment. A second Escape in that time must not leave the page.
    isGoingBack.current = true;
    void navigate(-1);
  }

  return { isOpen, open, close, removeFromAddress };
}
