import { useMutation, useQueryClient } from '@tanstack/react-query';
import { turnOnTotp, type TurnOnTotpData } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

/** Returns the recovery codes, which can't be asked for again. */
export function useTurnOnTotp() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (body: TurnOnTotpData['body']) => (await turnOnTotp({ body })).data,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY });
    },
  });
}
