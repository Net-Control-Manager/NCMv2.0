import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { type AdminSearchRequest, searchAdmins, type SearchAdminsData } from '../../../api';
import { ADMINS_QUERY_KEY } from '../../../hooks/useAdminAction';

export function useAdmins(body: AdminSearchRequest, query: SearchAdminsData['query']) {
  return useQuery({
    queryKey: [...ADMINS_QUERY_KEY, 'search', body, query],
    queryFn: async ({ signal }) => (await searchAdmins({ body, query, signal })).data,
    placeholderData: keepPreviousData,
  });
}
