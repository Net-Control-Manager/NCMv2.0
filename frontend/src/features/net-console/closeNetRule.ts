/**
 * Closing a net must be confirmed with one's own callsign (spec A2B.1 AC12). Capitals and spaces
 * around it don't matter.
 */
export function isOwnCallsign(typed: string, ownCallsign: string) {
  const callsign = typed.trim().toUpperCase();
  return callsign !== '' && callsign === ownCallsign.toUpperCase();
}
