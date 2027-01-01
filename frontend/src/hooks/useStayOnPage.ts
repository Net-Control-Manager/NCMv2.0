import { useBeforeUnload, useBlocker } from 'react-router';

/**
 * Stops the visitor from leaving by accident. For links and the Back button inside NCM, the
 * returned blocker tells that they tried. For closing or reloading the tab, the browser asks.
 *
 * @param isNeeded false while nothing would be lost. It is asked at the moment of leaving.
 */
export function useStayOnPage(isNeeded: () => boolean = () => true) {
  useBeforeUnload((event) => {
    if (isNeeded()) event.preventDefault();
  });
  return useBlocker(isNeeded);
}
