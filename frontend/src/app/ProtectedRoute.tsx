import { useState } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router';
import type { SessionResponse } from '../api';
import { WithSession } from '../components/WithSession';
import { useSession } from '../hooks/useSession';
import type { LoginState } from '../lib/loginState';

const LOGIN_PATHS = { USER: '/login', ADMIN: '/admin/login' };

interface ProtectedRouteProps {
  account: keyof typeof LOGIN_PATHS;
}

/**
 * Shows its pages only to a fully logged-in account of this kind, and sends everyone else to that
 * account's login page, which also asks for an owed code. This is for convenience, not security:
 * the backend checks every request itself.
 */
export function ProtectedRoute({ account }: ProtectedRouteProps) {
  const { pathname, search, hash } = useLocation();
  const { data } = useSession();
  const isAllowed = (session: SessionResponse) =>
    session.visitor === account && session.owedStep === 'NONE';
  const [wasAllowed, setWasAllowed] = useState(false);
  if (data && isAllowed(data) && !wasAllowed) setWasAllowed(true);

  // Not after a logout: the next person in this browser shouldn't get to the last one's page.
  const loginState: LoginState = wasAllowed ? {} : { returnTo: { pathname, search, hash } };

  return (
    <WithSession>
      {(session) =>
        isAllowed(session) ? (
          <Outlet />
        ) : (
          <Navigate to={LOGIN_PATHS[account]} state={loginState} replace />
        )
      }
    </WithSession>
  );
}
