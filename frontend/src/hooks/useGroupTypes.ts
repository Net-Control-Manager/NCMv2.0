import { useQuery } from '@tanstack/react-query';
import { useGroupAccess } from './useGroupAccess';

/** The User's own Group Types, then the default ones. For an Admin only the default ones. */
export function useGroupTypes() {
  const { queryKey, endpoints } = useGroupAccess();
  return useQuery({
    queryKey: [...queryKey, 'types'],
    queryFn: async ({ signal }) => (await endpoints.getGroupTypes({ signal })).data,
  });
}
