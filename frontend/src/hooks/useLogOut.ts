import { useMutation } from '@tanstack/react-query';
import { logOut } from '../api';
import { useForgetLogin } from './useForgetLogin';

export function useLogOut() {
  const forgetLogin = useForgetLogin();
  return useMutation({ mutationFn: () => logOut(), onSuccess: forgetLogin });
}
