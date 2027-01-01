import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { type GroupSearchRequest, searchGroups, type SearchGroupsData } from '../../../api';
import { ADMIN_GROUPS_QUERY_KEY } from '../../../lib/portalQueries';

/** For Admins: one page of all Groups. */
export function useListedGroups(body: GroupSearchRequest, query: SearchGroupsData['query']) {
  return useQuery({
    queryKey: [...ADMIN_GROUPS_QUERY_KEY, 'list', body, query],
    queryFn: async ({ signal }) => (await searchGroups({ body, query, signal })).data,
    placeholderData: keepPreviousData,
  });
}
