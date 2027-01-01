import { queryOptions, useQuery } from '@tanstack/react-query';
import { getRollCalls } from '../../../api';
import { groupQueryKey } from '../../../hooks/useGroups';

export const rollCallsQuery = (groupId: string) =>
  queryOptions({
    queryKey: [...groupQueryKey(groupId), 'roll-calls'],
    queryFn: async ({ signal }) => (await getRollCalls({ path: { groupId }, signal })).data,
  });

/** The Roll Calls of a Group, by name, with all their callsigns. */
export function useRollCalls(groupId: string) {
  return useQuery(rollCallsQuery(groupId));
}
