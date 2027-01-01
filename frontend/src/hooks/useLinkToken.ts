import { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { forgetLinkToken, readLinkToken } from '../lib/linkToken';

/**
 * The token of a one-use link from an email: the part of the address after `#`, or '' if there is
 * none. It gives access to an account. `takeLinkTokenFromAddress` removes it when NCM starts. Only
 * a second link, opened in the same tab, still has it in the address, and it is removed here at
 * once. The rest of the history entry stays, such as `?signin`. Reading it doesn't use up the link.
 */
export function useLinkToken() {
  const location = useLocation();
  const { search, hash } = location;
  const state: unknown = location.state;
  const navigate = useNavigate();
  const [token, setToken] = useState(readLinkToken);

  // From now on only this page knows it.
  useEffect(forgetLinkToken, []);

  const openedToken = hash.slice(1);
  if (openedToken && openedToken !== token) setToken(openedToken);

  useEffect(() => {
    if (openedToken) void navigate({ search, hash: '' }, { replace: true, state });
  }, [openedToken, search, state, navigate]);

  return token;
}
