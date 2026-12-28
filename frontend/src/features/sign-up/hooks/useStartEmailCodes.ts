import { useMutation } from '@tanstack/react-query';
import { startEmailCodes } from '../../../api';

/** Sends a code to the User's address. A new code cancels the last one. */
export function useStartEmailCodes() {
  return useMutation({ mutationFn: () => startEmailCodes() });
}
