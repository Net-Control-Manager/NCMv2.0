import { useEffect, useRef } from 'react';

/**
 * Gives the focus to the first button of a table row when its editing ends, because the field or
 * button that had it is gone. Attach the ref to the row.
 */
export function useFocusAfterEditing(isEdited: boolean) {
  const rowRef = useRef<HTMLTableRowElement>(null);
  const wasEdited = useRef(false);

  useEffect(() => {
    if (wasEdited.current && !isEdited) rowRef.current?.querySelector('button')?.focus();
    wasEdited.current = isEdited;
  }, [isEdited]);

  return rowRef;
}
