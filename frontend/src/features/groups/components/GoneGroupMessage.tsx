import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router';
import { ActionOutcome } from '../../../components/ActionOutcome';
import type { GoneGroupState } from '../goneGroup';

/** After this User left or deleted a Group. It gets the focus, because the button is gone. */
export function GoneGroupMessage() {
  const { goneGroup } = (useLocation().state ?? {}) as GoneGroupState;
  const outcomeRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (goneGroup) outcomeRef.current?.focus();
  }, [goneGroup]);

  return (
    <ActionOutcome ref={outcomeRef} error={undefined}>
      {goneGroup}
    </ActionOutcome>
  );
}
