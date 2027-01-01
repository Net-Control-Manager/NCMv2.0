import { useQuery } from '@tanstack/react-query';
import { getSystemError } from '../../../api';
import { SYSTEM_ERRORS_QUERY_KEY } from '../../../hooks/useSystemErrors';

export function useSystemError(id: number) {
  return useQuery({
    queryKey: [...SYSTEM_ERRORS_QUERY_KEY, 'error', id],
    queryFn: async ({ signal }) => (await getSystemError({ path: { id }, signal })).data,
  });
}
