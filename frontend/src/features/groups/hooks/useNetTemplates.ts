import { queryOptions, useQuery } from '@tanstack/react-query';
import { type GroupAccess, groupQueryKey, useGroupAccess } from '../../../hooks/useGroupAccess';

export const netTemplatesQuery = (access: GroupAccess, groupId: string) =>
  queryOptions({
    queryKey: [...groupQueryKey(access, groupId), 'net-templates'],
    queryFn: async ({ signal }) =>
      (await access.endpoints.getNetTemplates({ path: { groupId }, signal })).data,
  });

/** The Net Templates of a Group, by name, with everything in them. */
export function useNetTemplates(groupId: string) {
  return useQuery(netTemplatesQuery(useGroupAccess(), groupId));
}
