import { useMutation, useQueryClient } from '@tanstack/react-query';
import {
  acceptGroupInvitation,
  declineGroupInvitation,
  type GroupInvitationResponse,
} from '../../../api';
import { GROUPS_QUERY_KEY } from '../../../hooks/useGroups';

interface InvitationAnswer {
  invitation: GroupInvitationResponse;
  isAccepted: boolean;
}

/** Accepts or declines an invitation. */
export function useAnswerInvitation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ invitation: { id }, isAccepted }: InvitationAnswer) =>
      (isAccepted ? acceptGroupInvitation : declineGroupInvitation)({ path: { id } }),
    // Also after an error: the invitation may have ended in the meantime.
    onSettled: () => queryClient.invalidateQueries({ queryKey: GROUPS_QUERY_KEY }),
  });
}
