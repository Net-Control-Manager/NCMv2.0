import { queryOptions, useQuery } from '@tanstack/react-query';
import { getGroup } from '../../../api';
import { groupQueryKey } from '../../../hooks/useGroups';

export const groupQuery = (groupId: string) =>
  queryOptions({
    queryKey: [...groupQueryKey(groupId), 'details'],
    queryFn: async ({ signal }) => (await getGroup({ path: { groupId }, signal })).data,
  });

/** One Group that the logged-in User manages, with its frequencies. */
export function useGroup(groupId: string) {
  return useQuery(groupQuery(groupId));
}
