import { useMutation, useQueryClient } from '@tanstack/react-query';
import { logInAdmin, type LogInAdminData } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

/** The first login step. The reloaded session then tells which step comes next. */
export function useLogInAdmin() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: LogInAdminData['body']) => logInAdmin({ body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY }),
  });
}
