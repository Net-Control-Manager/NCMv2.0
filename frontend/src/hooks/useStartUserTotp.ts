import { startUserTotp } from '../api';
import { useSensitiveAction } from './useSensitiveAction';

/** Returns a new secret for the User's authenticator app. It does nothing until its first code. */
export function useStartUserTotp() {
  return useSensitiveAction(async () => (await startUserTotp()).data);
}
