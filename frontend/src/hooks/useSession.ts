import { useQuery } from '@tanstack/react-query';
import { getSession, type SessionResponse } from '../api';

export const SESSION_QUERY_KEY = ['session'];

/**
 * Who the visitor is, and the login step they still owe. Asked once per visit, because each answer
 * renews the session cookie. Invalidate it after everything that changes the login.
 */
export function useSession() {
  return useQuery({
    queryKey: SESSION_QUERY_KEY,
    queryFn: async ({ signal }) => (await getSession({ signal })).data,
    staleTime: Infinity,
    // An Admin who acts as a User may have stopped in another tab (spec A2.7 AC10).
    refetchOnWindowFocus: ({ state }) => (state.data?.impersonation ? 'always' : false),
  });
}

/** Whether this is a User who doesn't owe a login step. */
export function isLoggedInUser(session: SessionResponse | undefined) {
  return session?.visitor === 'USER' && session.owedStep === 'NONE';
}

/** Whether this is an Admin who doesn't owe a login step. */
export function isLoggedInAdmin(session: SessionResponse | undefined) {
  return session?.visitor === 'ADMIN' && session.owedStep === 'NONE';
}
