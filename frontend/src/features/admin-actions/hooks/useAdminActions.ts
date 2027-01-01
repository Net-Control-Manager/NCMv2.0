import { keepPreviousData, useQuery } from '@tanstack/react-query';
import {
  type AdminActionSearchRequest,
  searchAdminActions,
  type SearchAdminActionsData,
} from '../../../api';
import { LIVE_REFRESH, PORTAL_QUERY_KEY } from '../../../lib/portalQueries';

export function useAdminActions(
  body: AdminActionSearchRequest,
  query: SearchAdminActionsData['query'],
) {
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'admin-actions', body, query],
    queryFn: async ({ signal }) => (await searchAdminActions({ body, query, signal })).data,
    placeholderData: keepPreviousData,
    ...LIVE_REFRESH,
  });
}
