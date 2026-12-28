export type Theme = 'day' | 'night';

/** What was chosen in this browser. It counts for guests and Admins. */
const BROWSER_KEY = 'ncm-theme';

/** What the logged-in User's account said last. It only spares them a flash when NCM starts. */
const ACCOUNT_KEY = 'ncm-account-theme';

/** The theme chosen earlier in this browser. Day on the first visit. */
export function readSavedTheme(): Theme {
  return toTheme(localStorage.getItem(BROWSER_KEY));
}

export function saveTheme(theme: Theme) {
  localStorage.setItem(BROWSER_KEY, theme);
}

/** The theme for as long as the API hasn't told who the visitor is. */
export function readFirstTheme(): Theme {
  return toTheme(localStorage.getItem(ACCOUNT_KEY) ?? localStorage.getItem(BROWSER_KEY));
}

/** Keeps the account's theme for the next start, or forgets it if there is none. */
export function saveAccountTheme(theme: Theme | undefined) {
  if (theme) localStorage.setItem(ACCOUNT_KEY, theme);
  else localStorage.removeItem(ACCOUNT_KEY);
}

export function applyTheme(theme: Theme) {
  document.documentElement.dataset.theme = theme;
}

function toTheme(saved: string | null): Theme {
  return saved === 'night' ? 'night' : 'day';
}
