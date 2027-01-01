import { queryOptions, useQuery } from '@tanstack/react-query';
import { type GroupAccess, groupQueryKey, useGroupAccess } from '../../../hooks/useGroupAccess';

export const rollCallsQuery = (access: GroupAccess, groupId: string) =>
  queryOptions({
    queryKey: [...groupQueryKey(access, groupId), 'roll-calls'],
    queryFn: async ({ signal }) =>
      (await access.endpoints.getRollCalls({ path: { groupId }, signal })).data,
  });

/** The Roll Calls of a Group, by name, with all their callsigns. */
export function useRollCalls(groupId: string) {
  return useQuery(rollCallsQuery(useGroupAccess(), groupId));
}
