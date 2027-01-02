import { useQuery } from '@tanstack/react-query';
import { getUsedGroupTypes } from '../../../api';
import { ADMIN_GROUPS_QUERY_KEY } from '../../../lib/portalQueries';

/** For Admins: the names of the Group Types that Groups use, also typed and removed ones. */
export function useUsedGroupTypes() {
  return useQuery({
    queryKey: [...ADMIN_GROUPS_QUERY_KEY, 'used-types'],
    queryFn: async ({ signal }) => (await getUsedGroupTypes({ signal })).data,
  });
}
