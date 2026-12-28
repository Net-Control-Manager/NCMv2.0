import { useMutation } from '@tanstack/react-query';
import { useRecentLogin } from './useRecentLogin';

/**
 * A mutation that needs a recent login. Render a `RecentLoginDialog` with `recentLoginDialog`,
 * outside any form. The result is undefined if the visitor closed that dialog.
 */
export function useSensitiveAction<Variables = void, Result extends object = object>(
  action: (variables: Variables) => Promise<Result>,
) {
  const { runWithRecentLogin, recentLoginDialog } = useRecentLogin();
  const mutation = useMutation({
    mutationFn: (variables: Variables) => runWithRecentLogin(() => action(variables)),
  });
  return { ...mutation, recentLoginDialog };
}
