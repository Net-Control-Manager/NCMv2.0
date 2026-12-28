import { useMutation, useQueryClient } from '@tanstack/react-query';
import type { AccountResponse } from '../api';
import { ACCOUNT_QUERY_KEY } from './useAccount';

/** For changes that the API answers with the whole account. They are sent one after another. */
export function useAccountChange<Variables>(
  change: (variables: Variables) => Promise<{ data: AccountResponse }>,
) {
  const queryClient = useQueryClient();
  return useMutation({
    scope: { id: 'accountChange' },
    mutationFn: change,
    // An answer from before the change must not replace the new one.
    onMutate: () => queryClient.cancelQueries({ queryKey: ACCOUNT_QUERY_KEY }),
    onSuccess: ({ data: account }) => {
      queryClient.setQueryData(ACCOUNT_QUERY_KEY, account);
    },
  });
}
