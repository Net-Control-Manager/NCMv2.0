import { useBeforeUnload, useBlocker } from 'react-router';

/**
 * Stops the visitor from leaving by accident. For links and the Back button inside NCM, the
 * returned blocker tells that they tried. For closing or reloading the tab, the browser asks.
 */
export function useStayOnPage() {
  useBeforeUnload((event) => {
    event.preventDefault();
  });
  return useBlocker(true);
}
