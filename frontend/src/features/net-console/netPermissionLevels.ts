/** What a Station may do in a net. */
export const NET_PERMISSION_LEVELS = {
  view: 'View Only',
  full: 'Full Control',
  editNet: 'Edit Net Details',
  editStations: 'Edit Stations',
};

export type NetPermissionLevel = keyof typeof NET_PERMISSION_LEVELS;
