/** Every dialog that has an address, such as `?announce`. */
export const DIALOG_NAMES = [
  'signin',
  'edit',
  'announce',
  'operators',
  'reports',
  'close',
] as const;

export type DialogName = (typeof DIALOG_NAMES)[number];
