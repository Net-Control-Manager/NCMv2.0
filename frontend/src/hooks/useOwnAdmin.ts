import { useQuery } from '@tanstack/react-query';
import { getOwnAdmin } from '../api';
import { ADMINS_QUERY_KEY } from './useAdminAction';

/** The logged-in Admin's own account. */
export function useOwnAdmin() {
  return useQuery({
    queryKey: [...ADMINS_QUERY_KEY, 'own'],
    queryFn: async ({ signal }) => (await getOwnAdmin({ signal })).data,
  });
}
