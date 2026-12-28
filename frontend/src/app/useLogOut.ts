import { hashKey, useMutation, useQueryClient } from '@tanstack/react-query';
import { logOut } from '../api';
import { SESSION_QUERY_KEY } from '../hooks/useSession';

/** Forgets everything that was loaded, and asks who the visitor is now. */
export function useLogOut() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => logOut(),
    onSuccess: () => {
      // The session comes first: without it, the protected pages close.
      const newSession = queryClient.resetQueries({ queryKey: SESSION_QUERY_KEY });
      queryClient.removeQueries({
        predicate: ({ queryHash }) => queryHash !== hashKey(SESSION_QUERY_KEY),
      });
      return newSession;
    },
  });
}
