/**
 * Ten times the longest text, because Word and web pages add much to it. Browsers need minutes for
 * some longer texts that were made on purpose, and the page is frozen meanwhile.
 */
export const MAX_PASTED_CHARACTERS = 200_000;

const READABLE_TYPES = ['text/html', 'text/plain', 'text/uri-list'];

/**
 * Stops pasting or dropping before the editor or the browser reads anything, and returns whether it
 * did. Without a text, such as for a screenshot, the editor would let the browser paste into the
 * page itself, where NCM's security rules block the picture.
 */
export function refusePaste(
  event: Event,
  content: DataTransfer | null,
  onTooLong: () => void,
): boolean {
  if (!content) return false;
  const length = Math.max(...READABLE_TYPES.map((type) => content.getData(type).length));
  if (length > 0 && length <= MAX_PASTED_CHARACTERS) return false;

  event.preventDefault();
  if (length > 0) onTooLong();
  return true;
}
