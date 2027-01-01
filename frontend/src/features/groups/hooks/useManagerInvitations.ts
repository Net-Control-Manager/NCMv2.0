import { useQuery } from '@tanstack/react-query';
import { getManagerInvitations } from '../../../api';
import { groupQueryKey } from '../../../hooks/useGroups';

/** The open invitations to manage a Group. */
export function useManagerInvitations(groupId: string) {
  return useQuery({
    queryKey: [...groupQueryKey(groupId), 'manager-invitations'],
    queryFn: async ({ signal }) =>
      (await getManagerInvitations({ path: { groupId }, signal })).data,
  });
}
