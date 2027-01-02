import { useQuery } from '@tanstack/react-query';
import { groupQueryKey, useGroupAccess } from '../../../hooks/useGroupAccess';

/** The open invitations to manage a Group. */
export function useManagerInvitations(groupId: string) {
  const access = useGroupAccess();
  return useQuery({
    queryKey: [...groupQueryKey(access, groupId), 'manager-invitations'],
    queryFn: async ({ signal }) =>
      (await access.endpoints.getInvitations({ path: { groupId }, signal })).data,
  });
}
