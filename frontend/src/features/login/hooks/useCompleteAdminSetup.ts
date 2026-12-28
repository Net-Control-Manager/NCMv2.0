import { useMutation } from '@tanstack/react-query';
import { completeSetup, type CompleteAdminSetupRequest } from '../../../api';

/**
 * Returns the recovery codes, which can't be asked for again. So this doesn't reload the session:
 * that would leave the page before the Admin has saved them.
 */
export function useCompleteAdminSetup() {
  return useMutation({
    mutationFn: async (body: CompleteAdminSetupRequest) => (await completeSetup({ body })).data,
  });
}
