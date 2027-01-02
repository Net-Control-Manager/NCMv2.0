import { queryOptions, useQuery } from '@tanstack/react-query';
import { type GroupAccess, groupQueryKey, useGroupAccess } from '../../../hooks/useGroupAccess';

export const groupQuery = (access: GroupAccess, groupId: string) =>
  queryOptions({
    queryKey: [...groupQueryKey(access, groupId), 'details'],
    queryFn: async ({ signal }) =>
      (await access.endpoints.getGroup({ path: { groupId }, signal })).data,
  });

/** One Group that the logged-in User manages, with its frequencies. */
export function useGroup(groupId: string) {
  return useQuery(groupQuery(useGroupAccess(), groupId));
}
