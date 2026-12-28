import { Navigate, Outlet } from 'react-router';
import { WithSession } from '../components/WithSession';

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
  return (
    <WithSession>
      {({ visitor, owedStep }) =>
        visitor === account && owedStep === 'NONE' ? (
          <Outlet />
        ) : (
          <Navigate to={LOGIN_PATHS[account]} replace />
        )
      }
    </WithSession>
  );
}
