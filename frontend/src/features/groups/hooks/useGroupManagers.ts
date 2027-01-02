import { useQuery } from '@tanstack/react-query';
import { groupQueryKey, useGroupAccess } from '../../../hooks/useGroupAccess';

/** Everyone who manages a Group, the first manager first. */
export function useGroupManagers(groupId: string) {
  const access = useGroupAccess();
  return useQuery({
    queryKey: [...groupQueryKey(access, groupId), 'managers'],
    queryFn: async ({ signal }) =>
      (await access.endpoints.getManagers({ path: { groupId }, signal })).data,
  });
}
