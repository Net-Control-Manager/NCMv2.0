import { useMutation, useQueryClient } from '@tanstack/react-query';
import { GROUPS_QUERY_KEY } from './useGroups';
import { readProblem } from '../lib/problem';

/**
 * A change of a Group. When it ends, what NCM has now is already loaded, also if it was refused:
 * then someone else may have changed the Group.
 */
export function useGroupChange<Variables, Result>(
  change: (variables: Variables) => Promise<Result>,
) {
  const queryClient = useQueryClient();
  const loadAgain = () => queryClient.invalidateQueries({ queryKey: GROUPS_QUERY_KEY });
  return useMutation({
    mutationFn: change,
    onSuccess: loadAgain,
    // Without an answer of NCM, loading again would only make the visitor wait for the message.
    onError: (error) => (readProblem(error) ? loadAgain() : undefined),
  });
}
