import { useMutation, useQueryClient } from '@tanstack/react-query';
import { logIn, logInAdmin, type LogInData } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

const LOG_IN = { USER: logIn, ADMIN: logInAdmin };

export type LoginAccount = keyof typeof LOG_IN;

/** The first login step. The reloaded session then tells which step comes next. */
export function usePasswordLogin(account: LoginAccount) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: LogInData['body']) => LOG_IN[account]({ body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY }),
  });
}
