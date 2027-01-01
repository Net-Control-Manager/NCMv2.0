import { useQueryClient } from '@tanstack/react-query';
import { PORTAL_QUERY_KEY } from '../lib/portalQueries';
import { useSensitiveAction } from './useSensitiveAction';

/** The list of Admins, and the Admin's own account below it. */
export const ADMINS_QUERY_KEY = [...PORTAL_QUERY_KEY, 'admins'];

/** A change in the portal, after which what it changed is loaded again. */
export function useAdminAction<Variables = void, Result extends object = object>(
  action: (variables: Variables) => Promise<Result>,
  changedQueryKey = ADMINS_QUERY_KEY,
) {
  const queryClient = useQueryClient();
  return useSensitiveAction(async (variables: Variables) => {
    const result = await action(variables);
    await queryClient.invalidateQueries({ queryKey: changedQueryKey });
    return result;
  });
}
