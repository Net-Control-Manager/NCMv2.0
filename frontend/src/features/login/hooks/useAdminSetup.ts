import { useQuery } from '@tanstack/react-query';
import { startTotp } from '../../../api';

/**
 * What a new Admin's setup needs, such as the secret for their authenticator app. Each request
 * replaces the last secret, so it is never asked again while its QR code is on the screen, and it
 * is forgotten as soon as that is gone.
 */
export function useAdminSetup() {
  return useQuery({
    queryKey: ['adminSetup'],
    queryFn: async () => (await startTotp()).data,
    staleTime: Infinity,
    gcTime: 0,
    retry: false,
  });
}
