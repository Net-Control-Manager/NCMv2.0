import { queryOptions, useQuery } from '@tanstack/react-query';
import { getNetTemplates } from '../../../api';
import { groupQueryKey } from '../../../hooks/useGroups';

export const netTemplatesQuery = (groupId: string) =>
  queryOptions({
    queryKey: [...groupQueryKey(groupId), 'net-templates'],
    queryFn: async ({ signal }) => (await getNetTemplates({ path: { groupId }, signal })).data,
  });

/** The Net Templates of a Group, by name, with everything in them. */
export function useNetTemplates(groupId: string) {
  return useQuery(netTemplatesQuery(groupId));
}
