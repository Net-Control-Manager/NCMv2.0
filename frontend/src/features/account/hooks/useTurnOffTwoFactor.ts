import { useQueryClient } from '@tanstack/react-query';
import { turnOffEmailCodes, turnOffTotp } from '../../../api';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

const TURN_OFF = { TOTP: turnOffTotp, EMAIL: turnOffEmailCodes };

export function useTurnOffTwoFactor(method: keyof typeof TURN_OFF) {
  const queryClient = useQueryClient();
  return useSensitiveAction(async () => {
    const answer = await TURN_OFF[method]();
    await queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY });
    return answer;
  });
}
