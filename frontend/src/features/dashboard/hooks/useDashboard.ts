import { useQuery } from '@tanstack/react-query';
import { getDashboard } from '../../../api';
import { PORTAL_QUERY_KEY } from '../../../lib/portalQueries';

/** Loaded when the page opens or gets the focus, never regularly (spec A2.7 §5, decision 3). */
export function useDashboard() {
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'dashboard'],
    queryFn: async ({ signal }) => (await getDashboard({ signal })).data,
  });
}
