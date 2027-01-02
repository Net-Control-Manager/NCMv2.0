import type { ShownManager } from '../../lib/groupEndpoints';

/** What managers call each other: the callsign, or the address of someone without a Station. */
export function managerName({ callsign, email }: ShownManager) {
  return callsign ?? email ?? 'This manager';
}
