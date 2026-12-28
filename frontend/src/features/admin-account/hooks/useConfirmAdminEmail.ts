import { useMutation } from '@tanstack/react-query';
import { confirmAdminEmailChange } from '../../../api';

export function useConfirmAdminEmail() {
  return useMutation({
    mutationFn: (token: string) => confirmAdminEmailChange({ body: { token } }),
  });
}
