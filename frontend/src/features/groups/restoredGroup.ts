import type { ShownManager } from '../../lib/groupEndpoints';
import { managerName } from './managerName';

/**
 * What came back with a Group and what didn't (spec A3.7 AC4).
 *
 * @param managers missing if they aren't known, because they couldn't be loaded
 */
export function describeRestored(name: string, managers?: ShownManager[]) {
  return [
    `${name} is restored.`,
    managers && describeWhoCanOpenIt(managers),
    'Its old invitations stay ended. Invite those people again if they should manage it.',
  ]
    .filter(Boolean)
    .join(' ');
}

function describeWhoCanOpenIt(managers: ShownManager[]) {
  const active = managers.filter(({ isSuspended }) => !isSuspended).map(managerName);
  return active.length > 0
    ? `These managers can open it again: ${active.join(', ')}.`
    : 'No manager can log in, so add one under Group Managers.';
}
