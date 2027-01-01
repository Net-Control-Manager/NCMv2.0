import type { GroupManagerResponse } from '../../api';

/** What managers call each other: the callsign, or the address of someone without a Station. */
export function managerName({ callsign, email }: GroupManagerResponse) {
  return callsign ?? email ?? 'This manager';
}
