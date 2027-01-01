import { useQuery } from '@tanstack/react-query';
import { getGroupInvitations } from '../../../api';
import { GROUPS_QUERY_KEY } from '../../../hooks/useGroups';

/** The open invitations to the address of the logged-in User's account. */
export function useGroupInvitations() {
  return useQuery({
    queryKey: [...GROUPS_QUERY_KEY, 'invitations'],
    queryFn: async ({ signal }) => (await getGroupInvitations({ signal })).data,
  });
}
