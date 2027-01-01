import type { Announcements, UniqueIdentifier } from '@dnd-kit/core';

/** Read to screen readers at each handle. */
export const MOVING_INSTRUCTIONS =
  'To change the order, press Space or Enter on a handle. Move the callsign with the up and down arrow keys. Press Space or Enter again to drop it, or Escape to put it back.';

/** What screen readers say while a callsign is moved. */
export function callsignAnnouncements(callsigns: string[]): Announcements {
  const placeOf = (callsign: UniqueIdentifier) =>
    `place ${(callsigns.indexOf(callsign.toString()) + 1).toString()} of ${callsigns.length.toString()}`;
  /** Also for the start, because dnd-kit then reports the callsign over its own place at once. */
  const atOldPlace = (callsign: UniqueIdentifier) =>
    `${callsign.toString()} is picked up, at its old ${placeOf(callsign)}.`;

  return {
    onDragStart: ({ active }) => atOldPlace(active.id),
    onDragOver: ({ active, over }) => {
      if (!over) return;
      return over.id === active.id
        ? atOldPlace(active.id)
        : `${active.id.toString()} is now over ${placeOf(over.id)}.`;
    },
    onDragEnd: ({ active, over }) =>
      `${active.id.toString()} is dropped at ${placeOf(over?.id ?? active.id)}.`,
    onDragCancel: ({ active }) => `${active.id.toString()} is back at ${placeOf(active.id)}.`,
  };
}
