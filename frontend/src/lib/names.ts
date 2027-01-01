/** Whether two names mean the same. NCM ignores capitals in names that someone types. */
export const isSameName = (one: string, other: string) => one.toLowerCase() === other.toLowerCase();

/** The one among these names that means the same, as it is written there. */
export const findSame = (names: string[], name: string) =>
  names.find((known) => isSameName(known, name));
