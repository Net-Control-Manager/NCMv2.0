import { useQuery } from '@tanstack/react-query';
import { startTotp } from '../../../api';

/**
 * The secret for a new Admin's authenticator app. Each request replaces the last secret, so it is
 * never asked again while its QR code is on the screen, and it is forgotten as soon as that is gone.
 */
export function useTotpSetup() {
  return useQuery({
    queryKey: ['totpSetup'],
    queryFn: async () => (await startTotp()).data,
    staleTime: Infinity,
    gcTime: 0,
    retry: false,
  });
}
