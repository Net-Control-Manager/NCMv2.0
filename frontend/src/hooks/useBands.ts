import { useQuery } from '@tanstack/react-query';
import { useGroupAccess } from './useGroupAccess';

/** The User's own Bands, then the default ones. For an Admin only the default ones. */
export function useBands() {
  const { queryKey, endpoints } = useGroupAccess();
  return useQuery({
    queryKey: [...queryKey, 'bands'],
    queryFn: async ({ signal }) => (await endpoints.getBands({ signal })).data,
  });
}
