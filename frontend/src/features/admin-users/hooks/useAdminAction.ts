import { useQueryClient } from '@tanstack/react-query';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';
import { ADMINS_QUERY_KEY } from './useAdmins';

/** A change to the Admins, after which the list is loaded again. */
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
