import { useMutation, useQueryClient } from '@tanstack/react-query';
import { completePasswordReset, type CompletePasswordResetRequest } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

/** Ends all logins of the account, maybe also this browser's, so the session is loaded again. */
export function useCompletePasswordReset() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (body: CompletePasswordResetRequest) =>
      (await completePasswordReset({ body })).data,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY }),
  });
}
