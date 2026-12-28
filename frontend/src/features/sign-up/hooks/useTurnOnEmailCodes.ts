import { useMutation, useQueryClient } from '@tanstack/react-query';
import { turnOnEmailCodes, type TurnOnEmailCodesData } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

export function useTurnOnEmailCodes() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: TurnOnEmailCodesData['body']) => turnOnEmailCodes({ body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY }),
  });
}
