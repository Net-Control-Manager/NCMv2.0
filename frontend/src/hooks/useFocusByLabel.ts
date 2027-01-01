import { useEffect } from 'react';

/** For an input that isn't a form field: the browser gives only those the focus by their label. */
export function useFocusByLabel(labelId: string, focus: () => void) {
  useEffect(() => {
    const label = document.getElementById(labelId);
    label?.addEventListener('click', focus);
    return () => label?.removeEventListener('click', focus);
  }, [labelId, focus]);
}
