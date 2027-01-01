import { useQuery } from '@tanstack/react-query';
import { getGroupTypes } from '../api';
import { GROUPS_QUERY_KEY } from './useGroups';

/** The User's own Group Types, then the default ones. */
export function useGroupTypes() {
  return useQuery({
    queryKey: [...GROUPS_QUERY_KEY, 'types'],
    queryFn: async ({ signal }) => (await getGroupTypes({ signal })).data,
  });
}
