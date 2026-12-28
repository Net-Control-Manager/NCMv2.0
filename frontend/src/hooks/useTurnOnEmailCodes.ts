import { useQueryClient } from '@tanstack/react-query';
import { turnOnEmailCodes, type TurnOnEmailCodesData } from '../api';
import { useSensitiveAction } from './useSensitiveAction';
import { SESSION_QUERY_KEY } from './useSession';

export function useTurnOnEmailCodes() {
  const queryClient = useQueryClient();
  return useSensitiveAction(async (body: TurnOnEmailCodesData['body']) => {
    const answer = await turnOnEmailCodes({ body });
    await queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY });
    return answer;
  });
}
