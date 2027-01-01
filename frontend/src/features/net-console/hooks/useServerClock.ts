import { useEffect, useState } from 'react';
import { useSystemInfo } from '../../../hooks/useSystemInfo';

const SECOND = 1_000;

/**
 * The time of NCM's server, to about a second, also if this computer's clock is wrong (spec A2B.1
 * AC7). Renders every second, so use it only in the clock. There is no time until it is known.
 */
export function useServerClock() {
  const { data, isError } = useSystemInfo();
  const serverLead = data?.serverLead;
  const [computerTime, setComputerTime] = useState(() => Date.now());

  useEffect(() => {
    if (serverLead === undefined) return;
    let timer: number;
    function waitForNextSecond(lead: number) {
      timer = window.setTimeout(
        () => {
          setComputerTime(Date.now());
          waitForNextSecond(lead);
        },
        SECOND - ((Date.now() + lead) % SECOND),
      );
    }
    waitForNextSecond(serverLead);
    return () => {
      window.clearTimeout(timer);
    };
  }, [serverLead]);

  return {
    time: serverLead === undefined ? undefined : new Date(computerTime + serverLead),
    isUnavailable: isError || (!!data && serverLead === undefined),
  };
}
