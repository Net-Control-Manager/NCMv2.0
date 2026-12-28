import { useQuery } from '@tanstack/react-query';
import { getAccount } from '../api';
import { isLoggedInUser, useSession } from './useSession';

export const ACCOUNT_QUERY_KEY = ['account'];

/** The logged-in User's own account. Not asked for, and undefined, for anyone else. */
export function useAccount() {
  const { data: session } = useSession();
  return useQuery({
    queryKey: ACCOUNT_QUERY_KEY,
    queryFn: async ({ signal }) => (await getAccount({ signal })).data,
    enabled: isLoggedInUser(session),
  });
}
