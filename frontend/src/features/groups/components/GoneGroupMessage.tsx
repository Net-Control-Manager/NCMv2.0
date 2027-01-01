import { useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { ActionOutcome } from '../../../components/ActionOutcome';
import type { GoneGroupState } from '../goneGroup';

/**
 * After this User left or deleted a Group. It gets the focus, because the button is gone. The text
 * is taken out of the history entry at once, so it is shown only once: the next person who logs in
 * in this tab must not read it after going Back.
 */
export function GoneGroupMessage() {
  const location = useLocation();
  const { pathname, search, hash } = location;
  const { goneGroup } = (location.state ?? {}) as GoneGroupState;
  const [message] = useState(goneGroup);
  const navigate = useNavigate();
  const outcomeRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!goneGroup) return;
    outcomeRef.current?.focus();
    void navigate({ pathname, search, hash }, { replace: true });
  }, [goneGroup, navigate, pathname, search, hash]);

  return (
    <ActionOutcome ref={outcomeRef} error={undefined}>
      {message}
    </ActionOutcome>
  );
}
