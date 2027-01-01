import { useAdminAction } from '../../../hooks/useAdminAction';
import { PORTAL_QUERY_KEY } from '../../../lib/portalQueries';

export const USERS_QUERY_KEY = [...PORTAL_QUERY_KEY, 'users'];

/** Something an Admin does with a User, after which the list is loaded again. */
export function useUserAction<Variables = void, Result extends object = object>(
  action: (variables: Variables) => Promise<Result>,
) {
  return useAdminAction(action, USERS_QUERY_KEY);
}
