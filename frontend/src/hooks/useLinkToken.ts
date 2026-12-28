import { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router';

/**
 * The token of a one-use link from an email: the part of the address after `#`, or '' if there is
 * none. It gives access to an account, so it is removed from the address bar and the tab's history
 * at once. Reading it doesn't use up the link.
 */
export function useLinkToken() {
  const { hash } = useLocation();
  const navigate = useNavigate();
  const [token, setToken] = useState('');

  const openedToken = hash.slice(1);
  if (openedToken && openedToken !== token) setToken(openedToken);

  useEffect(() => {
    if (openedToken) void navigate({ hash: '' }, { replace: true });
  }, [openedToken, navigate]);

  return token;
}
