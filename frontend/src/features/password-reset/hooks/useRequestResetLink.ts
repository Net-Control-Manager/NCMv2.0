import { useMutation } from '@tanstack/react-query';
import {
  type PasswordResetLinkRequest,
  requestAdminResetLink,
  requestUserResetLink,
} from '../../../api';

const REQUEST_LINK = { USER: requestUserResetLink, ADMIN: requestAdminResetLink };

export function useRequestResetLink(account: keyof typeof REQUEST_LINK) {
  return useMutation({
    mutationFn: (body: PasswordResetLinkRequest) => REQUEST_LINK[account]({ body }),
  });
}
