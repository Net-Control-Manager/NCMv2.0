/** What Admins offer to all managers (spec A3.7 AC5). The ID is also the address of the section. */
export const DEFAULT_ENTRY_KINDS = [
  {
    id: 'group-types',
    label: 'Group Types',
    icon: 'operators',
    kind: 'GROUP_TYPE',
    name: 'Group Type',
    dialogName: 'new-group-type',
    usedBy: 'Groups',
  },
  {
    id: 'net-types',
    label: 'Net Types',
    icon: 'list',
    kind: 'NET_TYPE',
    name: 'Net Type',
    dialogName: 'new-net-type',
    usedBy: 'Net Templates',
  },
  {
    id: 'bands',
    label: 'Bands',
    icon: 'stations',
    kind: 'BAND',
    name: 'Band',
    dialogName: 'new-band',
    usedBy: 'Groups and Net Templates',
  },
] as const;

export type DefaultEntryKind = (typeof DEFAULT_ENTRY_KINDS)[number];
