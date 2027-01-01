import { useQuery } from '@tanstack/react-query';
import { getGroups } from '../api';

/** The start of every key for what belongs to the User's Groups, so all of it is loaded again at once. */
export const GROUPS_QUERY_KEY = ['groups'];

/** The Groups that the logged-in User manages. */
export function useGroups() {
  return useQuery({
    queryKey: [...GROUPS_QUERY_KEY, 'list'],
    queryFn: async ({ signal }) => (await getGroups({ signal })).data,
  });
}

/** The start of every key for one Group: its details and its managers. */
export const groupQueryKey = (groupId: string) => [...GROUPS_QUERY_KEY, 'group', groupId];
