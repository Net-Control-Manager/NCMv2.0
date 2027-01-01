import { useContext } from 'react';
import { useBeforeUnload, useBlocker } from 'react-router';
import { UnsavedWorkContext } from './useUnsavedWork';

/**
 * Stops the visitor from leaving by accident. For links and the Back button inside NCM, the
 * returned blocker tells that they tried. For closing or reloading the tab, the browser asks.
 *
 * The router supports only one of these at a time. So use it once on a page, and inside an
 * `UnsavedWorkGuard`, which has one, use `useUnsavedWork` or `useCloseQuestion` instead.
 *
 * @param isNeeded false while nothing would be lost. It is asked at the moment of leaving, with the
 *   path that the visitor goes to, or nothing if they close or reload the tab.
 */
export function useStayOnPage(isNeeded: (nextPath?: string) => boolean = () => true) {
  if (useContext(UnsavedWorkContext)) throw new Error('The UnsavedWorkGuard around this asks');
  useBeforeUnload((event) => {
    if (isNeeded()) event.preventDefault();
  });
  return useBlocker(({ nextLocation }) => isNeeded(nextLocation.pathname));
}
