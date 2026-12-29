import { hashKey, MutationCache, QueryCache, QueryClient } from '@tanstack/react-query';
import type { SessionResponse } from '../api';
import { ACCOUNT_QUERY_KEY } from '../hooks/useAccount';
import { ADMINS_QUERY_KEY } from '../hooks/useAdminAction';
import { SESSION_QUERY_KEY } from '../hooks/useSession';
import { readProblem } from '../lib/problem';

const LOGIN_ENDED_CODES = ['UNAUTHORIZED', 'SECOND_FACTOR_REQUIRED'];
const MAX_RETRIES = 3;

export function createQueryClient() {
  /** The session can end on the server at any time. Asking again sends the visitor to log in. */
  function checkSession(error: unknown) {
    const code = readProblem(error)?.code;
    if (code && LOGIN_ENDED_CODES.includes(code)) {
      void queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY });
    }
  }

  /** So the next User or Admin in this browser never sees the last one's account. */
  function forgetOldAccount(answer: unknown, { queryHash }: { queryHash: string }) {
    if (queryHash !== hashKey(SESSION_QUERY_KEY)) return;
    const { visitor } = answer as SessionResponse;
    if (visitor !== 'USER') queryClient.removeQueries({ queryKey: ACCOUNT_QUERY_KEY });
    if (visitor !== 'ADMIN') queryClient.removeQueries({ queryKey: ADMINS_QUERY_KEY });
  }

  const queryClient = new QueryClient({
    queryCache: new QueryCache({ onError: checkSession, onSuccess: forgetOldAccount }),
    mutationCache: new MutationCache({ onError: checkSession }),
    defaultOptions: {
      // An answer from the API itself won't change by asking again.
      queries: { retry: (failures, error) => !readProblem(error) && failures < MAX_RETRIES },
      // What was sent can hold passwords and codes. Don't keep it after the form is gone.
      mutations: { gcTime: 0 },
    },
  });
  return queryClient;
}
