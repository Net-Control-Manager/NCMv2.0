/**
 * Opens a page of NCM like a new visit, so nothing stays in memory. For when someone becomes, or
 * stops being, another account.
 */
export function loadPage(path: string) {
  window.location.assign(path);
}
