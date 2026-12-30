import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { type EmailLogSearchCriteria, searchEmailLog, type SearchEmailLogData } from '../../../api';
import { LIVE_REFRESH, PORTAL_QUERY_KEY } from '../../../lib/portalQueries';

export function useEmailLog(body: EmailLogSearchCriteria, query: SearchEmailLogData['query']) {
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'email-log', 'search', body, query],
    queryFn: async ({ signal }) => (await searchEmailLog({ body, query, signal })).data,
    placeholderData: keepPreviousData,
    ...LIVE_REFRESH,
  });
}
