import { useQuery } from '@tanstack/react-query';
import { getGroupManagers } from '../../../api';
import { groupQueryKey } from '../../../hooks/useGroups';

/** Everyone who manages a Group, the first manager first. */
export function useGroupManagers(groupId: string) {
  return useQuery({
    queryKey: [...groupQueryKey(groupId), 'managers'],
    queryFn: async ({ signal }) => (await getGroupManagers({ path: { groupId }, signal })).data,
  });
}
