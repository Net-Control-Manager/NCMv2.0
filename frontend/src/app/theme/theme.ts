export type Theme = 'day' | 'night';

const STORAGE_KEY = 'ncm-theme';

/** The theme chosen earlier in this browser. Day on the first visit. */
export function readSavedTheme(): Theme {
  return localStorage.getItem(STORAGE_KEY) === 'night' ? 'night' : 'day';
}

export function saveTheme(theme: Theme) {
  localStorage.setItem(STORAGE_KEY, theme);
}

export function applyTheme(theme: Theme) {
  document.documentElement.dataset.theme = theme;
}
