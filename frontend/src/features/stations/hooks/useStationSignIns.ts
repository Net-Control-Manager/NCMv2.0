import { keepPreviousData, useQuery } from '@tanstack/react-query';
import {
  searchStationTokens,
  type SearchStationTokensData,
  type StationTokenSearchRequest,
} from '../../../api';
import { STATIONS_QUERY_KEY } from './useStationAction';

export function useStationSignIns(
  body: StationTokenSearchRequest,
  query: SearchStationTokensData['query'],
) {
  return useQuery({
    queryKey: [...STATIONS_QUERY_KEY, 'sign-ins', body, query],
    queryFn: async ({ signal }) => (await searchStationTokens({ body, query, signal })).data,
    placeholderData: keepPreviousData,
  });
}
