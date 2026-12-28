import { useMutation, useQueryClient } from '@tanstack/react-query';
import { confirmEmailChange } from '../../../api';
import { ACCOUNT_QUERY_KEY } from '../../../hooks/useAccount';

export function useConfirmEmailChange() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (token: string) => confirmEmailChange({ body: { token } }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ACCOUNT_QUERY_KEY }),
  });
}
