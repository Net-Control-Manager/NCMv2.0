import { useMutation, useQueryClient } from '@tanstack/react-query';
import { enterSecondFactor, type EnterSecondFactorData } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

export function useEnterSecondFactor() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: EnterSecondFactorData['body']) => enterSecondFactor({ body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY }),
  });
}
