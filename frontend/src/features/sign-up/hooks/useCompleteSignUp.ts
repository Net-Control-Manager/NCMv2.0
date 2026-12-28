import { useMutation, useQueryClient } from '@tanstack/react-query';
import { completeSignUp, type CompleteSignUpRequest } from '../../../api';
import { ACCOUNT_QUERY_KEY } from '../../../hooks/useAccount';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

/** Creates the account. The browser is then logged in to it, so the session is loaded again. */
export function useCompleteSignUp() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: CompleteSignUpRequest) => completeSignUp({ body }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY });
      // Another User may have been logged in here until now.
      void queryClient.resetQueries({ queryKey: ACCOUNT_QUERY_KEY });
    },
  });
}
