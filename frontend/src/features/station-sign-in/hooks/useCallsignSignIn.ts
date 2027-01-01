import { useMutation, useQueryClient } from '@tanstack/react-query';
import { signInStation, signInTemporaryStation } from '../../../api';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';

const SIGN_IN = { FCC: signInStation, NON_HAM: signInTemporaryStation };

export type CallsignKind = keyof typeof SIGN_IN;

/** Signs this browser in as a Station, without an account. */
export function useCallsignSignIn(kind: CallsignKind) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (callsign: string) => SIGN_IN[kind]({ body: { callsign } }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY }),
  });
}
