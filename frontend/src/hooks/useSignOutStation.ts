import { useMutation } from '@tanstack/react-query';
import { signOutStation } from '../api';
import { useForgetLogin } from './useForgetLogin';

/** Ends this browser's callsign sign-in. */
export function useSignOutStation() {
  const forgetLogin = useForgetLogin();
  return useMutation({ mutationFn: () => signOutStation(), onSuccess: forgetLogin });
}
