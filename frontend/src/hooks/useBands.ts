import { useQuery } from '@tanstack/react-query';
import { getBands } from '../api';
import { GROUPS_QUERY_KEY } from './useGroups';

/** The User's own Bands, then the default ones. */
export function useBands() {
  return useQuery({
    queryKey: [...GROUPS_QUERY_KEY, 'bands'],
    queryFn: async ({ signal }) => (await getBands({ signal })).data,
  });
}
