import { useEffect } from 'react';

/**
 * While a callsign is moved, Escape only puts it back and doesn't also close the dialog. The dialog
 * ignores the key if it finds it prevented, so this must see it first.
 */
export function useKeepDialogOpen(isNeeded: boolean) {
  useEffect(() => {
    if (!isNeeded) return;
    const preventEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') event.preventDefault();
    };
    window.addEventListener('keydown', preventEscape, { capture: true });
    return () => {
      window.removeEventListener('keydown', preventEscape, { capture: true });
    };
  }, [isNeeded]);
}
