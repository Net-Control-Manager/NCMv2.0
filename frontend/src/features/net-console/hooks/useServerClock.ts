import { useEffect, useState } from 'react';
import { useSystemInfo } from '../../../hooks/useSystemInfo';

const SECOND = 1_000;
/** How far the computer's clock may drift before NCM asks the server for its time again. */
const LARGEST_DRIFT = 2 * SECOND;

/** Changes only if the computer's clock is corrected: `performance.now()` never is. */
const readClockSetting = () => Date.now() - performance.now();

/**
 * The time of NCM's server, to about a second, also if this computer's clock is wrong or changes
 * (spec A2B.1 AC7). Renders every second, so use it only in the clock. There is no time until it is
 * known.
 */
export function useServerClock() {
  const { data, dataUpdatedAt, isError, refetch } = useSystemInfo();
  const serverLead = data?.serverLead;
  const [tickTime, setTickTime] = useState(() => Date.now());
  // The answer may be newer than the last tick.
  const computerTime = Math.max(tickTime, dataUpdatedAt);

  useEffect(() => {
    if (serverLead === undefined) return;
    let timer: number;
    let clockSetting = readClockSetting();

    function askAgainIfTheClockChanged() {
      if (Math.abs(readClockSetting() - clockSetting) < LARGEST_DRIFT) return;
      clockSetting = readClockSetting();
      void refetch({ cancelRefetch: false });
    }

    function waitForNextSecond(lead: number) {
      timer = window.setTimeout(
        () => {
          setTickTime(Date.now());
          askAgainIfTheClockChanged();
          waitForNextSecond(lead);
        },
        SECOND - ((Date.now() + lead) % SECOND),
      );
    }
    waitForNextSecond(serverLead);
    return () => {
      window.clearTimeout(timer);
    };
  }, [serverLead, refetch]);

  return {
    time: serverLead === undefined ? undefined : new Date(computerTime + serverLead),
    isUnavailable: isError || (!!data && serverLead === undefined),
  };
}
