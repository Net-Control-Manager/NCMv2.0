import { useQuery } from '@tanstack/react-query';
import { getLoggedEmail } from '../../../api';
import { PORTAL_QUERY_KEY } from '../../../lib/portalQueries';

export function useLoggedEmail(id: string) {
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'email-log', 'email', id],
    queryFn: async ({ signal }) => (await getLoggedEmail({ path: { id }, signal })).data,
  });
}
