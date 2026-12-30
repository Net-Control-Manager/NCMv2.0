import { useQuery } from '@tanstack/react-query';
import { getStationLocation } from '../../../api';
import { STATIONS_QUERY_KEY } from './useStationAction';

export function useStationLocation(id: number) {
  return useQuery({
    queryKey: [...STATIONS_QUERY_KEY, 'location', id],
    queryFn: async ({ signal }) => (await getStationLocation({ path: { id }, signal })).data,
  });
}
