import { startEmailCodes } from '../api';
import { useSensitiveAction } from './useSensitiveAction';

/** Sends a code to the User's address. A new code cancels the last one. */
export function useStartEmailCodes() {
  return useSensitiveAction(() => startEmailCodes());
}
