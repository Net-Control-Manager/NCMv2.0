import { useQuery } from '@tanstack/react-query';
import { getSystemLogLine } from '../../../api';
import { PORTAL_QUERY_KEY } from '../../../lib/portalQueries';

/** A stored line never changes, so it is loaded once. */
export function useSystemLogLine(id: number) {
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'system-log', 'line', id],
    queryFn: async ({ signal }) => (await getSystemLogLine({ path: { id }, signal })).data,
    staleTime: Infinity,
  });
}
