import { useQuery } from '@tanstack/react-query';
import { getSystemInfo } from '../../../api';

export function useSystemInfo() {
  return useQuery({
    queryKey: ['systemInfo'],
    queryFn: async ({ signal }) => (await getSystemInfo({ signal })).data,
  });
}
