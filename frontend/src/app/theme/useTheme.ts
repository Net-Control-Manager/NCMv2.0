import { useState } from 'react';
import { applyTheme, readSavedTheme, saveTheme, type Theme } from './theme';

export function useTheme() {
  const [theme, setTheme] = useState(readSavedTheme);

  function changeTheme(newTheme: Theme) {
    applyTheme(newTheme);
    saveTheme(newTheme);
    setTheme(newTheme);
  }

  return { theme, changeTheme };
}
