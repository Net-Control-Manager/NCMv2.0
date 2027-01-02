/** Every dialog that has an address, such as `?announce`. */
export const DIALOG_NAMES = [
  'signin',
  'create-group',
  'new-roll-call',
  'new-preamble',
  'new-closing',
  'new-group-type',
  'new-net-type',
  'new-band',
  'edit',
  'announce',
  'operators',
  'reports',
  'close',
] as const;

export type DialogName = (typeof DIALOG_NAMES)[number];
