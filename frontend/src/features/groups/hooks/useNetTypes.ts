import { useQuery } from '@tanstack/react-query';
import { getNetTypes } from '../../../api';
import { GROUPS_QUERY_KEY } from '../../../hooks/useGroups';

/** The User's own Net Types, then the default ones. */
export function useNetTypes() {
  return useQuery({
    queryKey: [...GROUPS_QUERY_KEY, 'net-types'],
    queryFn: async ({ signal }) => (await getNetTypes({ signal })).data,
  });
}
