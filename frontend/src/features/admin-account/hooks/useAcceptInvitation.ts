import { useMutation, useQueryClient } from '@tanstack/react-query';
import { acceptAdminInvitation, type AcceptAdminInvitationRequest } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

/** Saves the password. The browser is then logged in, so the session is loaded again. */
export function useAcceptInvitation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: AcceptAdminInvitationRequest) => acceptAdminInvitation({ body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY }),
  });
}
