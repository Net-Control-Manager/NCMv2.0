import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useGroupAccess } from './useGroupAccess';
import { readProblem } from '../lib/problem';

/**
 * A change of a Group. When it ends, what NCM has now is already loaded, also if it was refused:
 * then someone else may have changed the Group.
 */
export function useGroupChange<Variables, Result>(
  change: (variables: Variables) => Promise<Result>,
) {
  const queryClient = useQueryClient();
  const { queryKey, run } = useGroupAccess();
  const loadAgain = () => queryClient.invalidateQueries({ queryKey });
  return useMutation({
    mutationFn: (variables: Variables) => run(() => change(variables)),
    onSuccess: loadAgain,
    // Without an answer of NCM, loading again would only make the visitor wait for the message.
    onError: (error) => (readProblem(error) ? loadAgain() : undefined),
  });
}
