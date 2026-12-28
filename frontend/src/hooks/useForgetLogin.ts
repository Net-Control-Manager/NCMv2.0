import { hashKey, useQueryClient } from '@tanstack/react-query';
import { SESSION_QUERY_KEY } from './useSession';

/** After the login ended: forgets everything that was loaded, and asks who the visitor is now. */
export function useForgetLogin() {
  const queryClient = useQueryClient();
  return () => {
    // The session comes first: without it, the protected pages close.
    const newSession = queryClient.resetQueries({ queryKey: SESSION_QUERY_KEY });
    queryClient.removeQueries({
      predicate: ({ queryHash }) => queryHash !== hashKey(SESSION_QUERY_KEY),
    });
    return newSession;
  };
}
