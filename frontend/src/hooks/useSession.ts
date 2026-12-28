import { useQuery } from '@tanstack/react-query';
import { getSession } from '../api';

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
  });
}
