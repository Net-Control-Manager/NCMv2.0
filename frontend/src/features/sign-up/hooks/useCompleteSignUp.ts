import { useMutation, useQueryClient } from '@tanstack/react-query';
import { completeSignUp, type CompleteSignUpRequest } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

/** Creates the account. The browser is then logged in to it, so the session is loaded again. */
export function useCompleteSignUp() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: CompleteSignUpRequest) => completeSignUp({ body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY }),
  });
}
