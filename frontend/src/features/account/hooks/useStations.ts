import { useQuery } from '@tanstack/react-query';
import { getStations } from '../../../api';

export const STATIONS_QUERY_KEY = ['stations'];

/** The logged-in User's own Stations. The session tells which one they act as. */
export function useStations() {
  return useQuery({
    queryKey: STATIONS_QUERY_KEY,
    queryFn: async ({ signal }) => (await getStations({ signal })).data,
  });
}
