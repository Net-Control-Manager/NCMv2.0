import { keepPreviousData, useQuery } from '@tanstack/react-query';
import {
  searchSystemErrors,
  type SearchSystemErrorsData,
  type SystemErrorSearchRequest,
} from '../api';
import { type LIVE_REFRESH, PORTAL_QUERY_KEY } from '../lib/portalQueries';

/** After a change to an error, invalidate this: it is the list and the notifications. */
export const SYSTEM_ERRORS_QUERY_KEY = [...PORTAL_QUERY_KEY, 'system-errors'];

export function useSystemErrors(
  body: SystemErrorSearchRequest,
  query: SearchSystemErrorsData['query'],
  refresh?: typeof LIVE_REFRESH,
) {
  return useQuery({
    queryKey: [...SYSTEM_ERRORS_QUERY_KEY, 'search', body, query],
    queryFn: async ({ signal }) => (await searchSystemErrors({ body, query, signal })).data,
    placeholderData: keepPreviousData,
    ...refresh,
  });
}
