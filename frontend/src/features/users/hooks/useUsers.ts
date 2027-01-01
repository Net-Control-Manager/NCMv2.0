import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { searchUsers, type SearchUsersData, type UserSearchRequest } from '../../../api';
import { USERS_QUERY_KEY } from './useUserAction';

export function useUsers(body: UserSearchRequest, query: SearchUsersData['query']) {
  return useQuery({
    queryKey: [...USERS_QUERY_KEY, body, query],
    queryFn: async ({ signal }) => (await searchUsers({ body, query, signal })).data,
    placeholderData: keepPreviousData,
  });
}
