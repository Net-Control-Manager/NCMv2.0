import { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router';

/**
 * The token of a one-use link from an email: the part of the address after `#`, or '' if there is
 * none. It gives access to an account, so it is removed from the address bar and the tab's history
 * at once. The rest of the address stays, such as `?signin`. Reading it doesn't use up the link.
 */
export function useLinkToken() {
  const { search, hash } = useLocation();
  const navigate = useNavigate();
  const [token, setToken] = useState('');

  const openedToken = hash.slice(1);
  if (openedToken && openedToken !== token) setToken(openedToken);

  useEffect(() => {
    if (openedToken) void navigate({ search, hash: '' }, { replace: true });
  }, [openedToken, search, navigate]);

  return token;
}
