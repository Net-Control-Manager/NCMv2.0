import { Navigate, Outlet } from 'react-router';
import { Button } from '../components/Button';
import { ButtonRow } from '../components/ButtonRow';
import { ErrorMessage } from '../components/ErrorMessage';
import { Page } from '../components/Page';
import { useSession } from '../hooks/useSession';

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
  const { data: session, isError, refetch } = useSession();

  if (session) {
    const isLoggedIn = session.visitor === account && session.owedStep === 'NONE';
    return isLoggedIn ? <Outlet /> : <Navigate to={LOGIN_PATHS[account]} replace />;
  }
  if (isError) {
    return (
      <Page title="NCM">
        <ErrorMessage>NCM could not be reached.</ErrorMessage>
        <ButtonRow>
          <Button onClick={() => void refetch()}>Try again</Button>
        </ButtonRow>
      </Page>
    );
  }
  return (
    <Page title="NCM">
      <p role="status">Loading…</p>
    </Page>
  );
}
