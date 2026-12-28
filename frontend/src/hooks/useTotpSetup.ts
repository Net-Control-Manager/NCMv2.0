import { useQuery } from '@tanstack/react-query';
import { startTotp, startUserTotp } from '../api';

const START_SETUP = { ADMIN: startTotp, USER: startUserTotp };

export type TotpAccount = keyof typeof START_SETUP;

/**
 * The secret for the authenticator app. Each request replaces the last secret, so it is never
 * asked again while its QR code is on the screen, and it is forgotten as soon as that is gone.
 */
export function useTotpSetup(account: TotpAccount) {
  return useQuery({
    queryKey: ['totpSetup', account],
    queryFn: async () => (await START_SETUP[account]()).data,
    staleTime: Infinity,
    gcTime: 0,
    retry: false,
  });
}
