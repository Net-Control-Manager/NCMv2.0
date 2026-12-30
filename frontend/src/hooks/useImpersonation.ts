import { useQueryClient } from '@tanstack/react-query';
import { useEffect, useRef } from 'react';
import type { SessionResponse } from '../api';
import { loadPage } from '../lib/loadPage';
import { SESSION_QUERY_KEY, useSession } from './useSession';

const SECOND_MS = 1_000;

/** Where to go when it has ended. A User here is one that another tab has started to act as. */
const HOME_PAGES: Record<SessionResponse['visitor'], string> = {
  ADMIN: '/admin/users',
  USER: '/',
  STATION: '/',
  GUEST: '/admin/login',
};

/**
 * The User that this Admin acts as, or undefined (spec A2.7 AC10). Asks the API again when the time
 * is over. When it has ended, for whatever reason, this leaves the page, so that none of the User's
 * data stays on the screen. Use it once, around all pages.
 */
export function useImpersonation() {
  const queryClient = useQueryClient();
  const { data: session, dataUpdatedAt } = useSession();
  const impersonation = session?.impersonation ?? undefined;
  const lastUserEmail = useRef<string>(undefined);
  // A second later, so that it is really over when the API is asked.
  const endsAt = impersonation && dataUpdatedAt + (impersonation.secondsLeft + 1) * SECOND_MS;

  useEffect(() => {
    if (!endsAt) return;
    const timer = setTimeout(() => {
      void queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY });
    }, endsAt - Date.now());
    return () => {
      clearTimeout(timer);
    };
  }, [endsAt, queryClient]);

  useEffect(() => {
    if (!session) return;
    if (lastUserEmail.current && lastUserEmail.current !== impersonation?.userEmail) {
      loadPage(HOME_PAGES[session.visitor]);
    }
    lastUserEmail.current = impersonation?.userEmail;
  }, [session, impersonation]);

  return impersonation && endsAt ? { userEmail: impersonation.userEmail, endsAt } : undefined;
}
