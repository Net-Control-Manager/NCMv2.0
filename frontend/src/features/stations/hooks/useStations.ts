import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { searchStations, type SearchStationsData, type StationSearchRequest } from '../../../api';
import { STATIONS_QUERY_KEY } from './useStationAction';

export function useStations(body: StationSearchRequest, query: SearchStationsData['query']) {
  return useQuery({
    queryKey: [...STATIONS_QUERY_KEY, body, query],
    queryFn: async ({ signal }) => (await searchStations({ body, query, signal })).data,
    placeholderData: keepPreviousData,
  });
}
