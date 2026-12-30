import { useLayoutEffect, useState } from 'react';
import { changePreferences } from '../../api';
import { useAccount } from '../../hooks/useAccount';
import { useAccountChange } from '../../hooks/useAccountChange';
import { isLoggedInUser, useSession } from '../../hooks/useSession';
import {
  applyTheme,
  readFirstTheme,
  readSavedTheme,
  saveAccountTheme,
  saveTheme,
  type Theme,
} from '../../lib/theme';

/**
 * A logged-in User has the theme of their account on every device (spec A2.2 AC18). The browser's
 * own theme is for everyone else, also for an Admin who acts as a User, and for a User who never
 * chose one.
 */
export function useTheme() {
  const { data: session, isLoading: isSessionLoading } = useSession();
  const { data: account, isLoading: isAccountLoading } = useAccount();
  const accountChange = useAccountChange((isDarkMode: boolean) =>
    changePreferences({ body: { isDarkMode } }),
  );
  const [browserTheme, setBrowserTheme] = useState(readSavedTheme);

  const isUser = isLoggedInUser(session) && !session?.impersonation;
  const isVisitorKnown = !!session && (!isUser || !!account);
  const isDarkMode = accountChange.isPending ? accountChange.variables : account?.isDarkMode;
  const accountTheme = isUser ? themeOf(isDarkMode) : undefined;
  const theme = isVisitorKnown ? (accountTheme ?? browserTheme) : readFirstTheme();

  useLayoutEffect(() => {
    applyTheme(theme);
    if (isVisitorKnown) saveAccountTheme(accountTheme);
  }, [theme, accountTheme, isVisitorKnown]);

  function changeTheme(newTheme: Theme) {
    if (isUser) {
      accountChange.mutate(newTheme === 'night');
      return;
    }
    saveTheme(newTheme);
    saveAccountTheme(undefined);
    setBrowserTheme(newTheme);
  }

  return {
    theme,
    changeTheme,
    isLoading: isSessionLoading || isAccountLoading,
    isSaveFailed: isUser && accountChange.isError,
  };
}

/** The API sends null for a User who never chose, although its types say undefined. */
function themeOf(isDarkMode: boolean | null | undefined): Theme | undefined {
  if (isDarkMode == null) return undefined;
  return isDarkMode ? 'night' : 'day';
}
