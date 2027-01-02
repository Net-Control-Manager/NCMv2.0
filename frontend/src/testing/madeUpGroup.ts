import type { GroupResponse } from '../api';

export const GROUP_ID = '0b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11';

/** What the API answers for one Group. What is empty is `null` there, though the types leave it out. */
export function madeUpGroup(changes: Partial<GroupResponse> = {}): GroupResponse {
  return {
    id: GROUP_ID,
    name: 'Example Radio Club',
    groupType: 'Club',
    groupTypeId: 'club',
    callsign: 'W1TST',
    website: 'https://example.org',
    description: 'We meet on Mondays.',
    frequencies: [],
    version: 3,
    isDeleted: false,
    ...changes,
  };
}
