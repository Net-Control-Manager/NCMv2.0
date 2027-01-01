import { useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { ActionOutcome } from '../../../components/ActionOutcome';
import type { ArrivalState } from '../arrivalMessage';

/**
 * What became of an action that ended on this page. It gets the focus, because the button is gone.
 * The text is taken out of the history entry at once, so it is shown only once: the next person who
 * logs in in this tab must not read it after going Back.
 */
export function ArrivalMessage() {
  const location = useLocation();
  const { pathname, search, hash } = location;
  const { arrivalMessage } = (location.state ?? {}) as ArrivalState;
  const [message] = useState(arrivalMessage);
  const navigate = useNavigate();
  const outcomeRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!arrivalMessage) return;
    outcomeRef.current?.focus();
    void navigate({ pathname, search, hash }, { replace: true });
  }, [arrivalMessage, navigate, pathname, search, hash]);

  return (
    <ActionOutcome ref={outcomeRef} error={undefined}>
      {message}
    </ActionOutcome>
  );
}
