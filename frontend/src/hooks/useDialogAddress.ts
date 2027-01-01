import { useEffect, useRef } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { DIALOG_NAMES, type DialogName } from './dialogNames';

const isDialogName = (name: string) => DIALOG_NAMES.some((dialog) => dialog === name);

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
  const isChanging = useRef(false);

  useEffect(() => {
    isChanging.current = false;
  }, [key]);

  // Not `URLSearchParams`, which would write `?announce=`.
  const names = search.slice(1).split('&').filter(Boolean);
  const isOpen = names.find(isDialogName) === name;

  /**
   * Adds a history entry, so Back closes the dialog. The names of other dialogs go: this page may
   * not have them, and then the first of them would keep this one closed.
   */
  function open() {
    if (isOpen || isChanging.current) return;
    isChanging.current = true;
    const otherNames = names.filter((other) => !isDialogName(other));
    void navigate(
      { search: [...otherNames, name].join('&'), hash },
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
    if (!isOpen || isChanging.current) return;
    if (state?.openedDialog !== name) {
      removeFromAddress();
      return;
    }
    // Going back takes a moment. A second Escape in that time must not leave the page.
    isChanging.current = true;
    void navigate(-1);
  }

  return { isOpen, open, close, removeFromAddress };
}
