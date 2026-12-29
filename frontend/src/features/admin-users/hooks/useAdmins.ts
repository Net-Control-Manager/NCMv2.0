import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { type AdminSearchRequest, searchAdmins, type SearchAdminsData } from '../../../api';

export const ADMINS_QUERY_KEY = ['admins'];

export function useAdmins(body: AdminSearchRequest, query: SearchAdminsData['query']) {
  return useQuery({
    queryKey: [...ADMINS_QUERY_KEY, body, query],
    queryFn: async ({ signal }) => (await searchAdmins({ body, query, signal })).data,
    placeholderData: keepPreviousData,
  });
}
