import { keepPreviousData, useQuery } from '@tanstack/react-query';
import {
  searchSystemLog,
  type SearchSystemLogData,
  type SystemLogSearchRequest,
} from '../../../api';
import { LIVE_REFRESH, PORTAL_QUERY_KEY } from '../../../lib/portalQueries';

export function useSystemLog(body: SystemLogSearchRequest, query: SearchSystemLogData['query']) {
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'system-log', 'search', body, query],
    queryFn: async ({ signal }) => (await searchSystemLog({ body, query, signal })).data,
    placeholderData: keepPreviousData,
    ...LIVE_REFRESH,
  });
}
