import { useQueryClient } from '@tanstack/react-query';
import { useSensitiveAction } from './useSensitiveAction';

/** The list of Admins, and the Admin's own account below it. */
export const ADMINS_QUERY_KEY = ['admins'];

/** A change to the Admins, after which they are loaded again. */
export function useAdminAction<Variables = void>(
  action: (variables: Variables) => Promise<object>,
) {
  const queryClient = useQueryClient();
  return useSensitiveAction(async (variables: Variables) => {
    const result = await action(variables);
    await queryClient.invalidateQueries({ queryKey: ADMINS_QUERY_KEY });
    return result;
  });
}
