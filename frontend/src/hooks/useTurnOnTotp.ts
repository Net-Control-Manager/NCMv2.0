import { useQueryClient } from '@tanstack/react-query';
import { turnOnTotp, type TurnOnTotpData } from '../api';
import { useSensitiveAction } from './useSensitiveAction';
import { SESSION_QUERY_KEY } from './useSession';

/** Returns the recovery codes, which can't be asked for again. */
export function useTurnOnTotp() {
  const queryClient = useQueryClient();
  return useSensitiveAction(async (body: TurnOnTotpData['body']) => {
    const { data: recoveryCodes } = await turnOnTotp({ body });
    void queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY });
    return recoveryCodes;
  });
}
