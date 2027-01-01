import type { ShownManager } from '../../lib/groupEndpoints';
import { managerName } from './managerName';

/** What came back with a Group and what didn't (spec A3.7 AC4). */
export function describeRestored(name: string, managers: ShownManager[] = []) {
  const active = managers.filter(({ isSuspended }) => !isSuspended).map(managerName);
  const whoCanOpenIt =
    active.length > 0
      ? `These managers can open it again: ${active.join(', ')}.`
      : 'No manager can log in, so add one under Group Managers.';
  return `${name} is restored. ${whoCanOpenIt} Its old invitations stay ended. Invite those people again if they should manage it.`;
}
