import { useQuery } from '@tanstack/react-query';
import { getSystemInfo } from '../api';

/** By how many milliseconds NCM's server is ahead of this computer. */
function readServerLead({ headers }: Response) {
  const serverTime = Date.parse(headers.get('Date') ?? '');
  return Number.isNaN(serverTime) ? undefined : serverTime - Date.now();
}

export function useSystemInfo() {
  return useQuery({
    queryKey: ['systemInfo'],
    queryFn: async ({ signal }) => {
      const { data, response } = await getSystemInfo({ signal });
      // Worked out as the answer arrives: unlike the time in it, the lead stays right in the cache.
      return { ...data, serverLead: readServerLead(response) };
    },
  });
}
