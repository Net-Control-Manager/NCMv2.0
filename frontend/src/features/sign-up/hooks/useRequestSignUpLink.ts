import { useMutation } from '@tanstack/react-query';
import { requestSignUpLink, type SignUpRequest } from '../../../api';

export function useRequestSignUpLink() {
  return useMutation({ mutationFn: (body: SignUpRequest) => requestSignUpLink({ body }) });
}
