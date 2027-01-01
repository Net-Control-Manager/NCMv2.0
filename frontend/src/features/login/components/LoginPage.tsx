import { Navigate, type Path, useLocation } from 'react-router';
import type { SessionResponse } from '../../../api';
import { ButtonLink } from '../../../components/ButtonLink';
import { Page } from '../../../components/Page';
import { WithSession } from '../../../components/WithSession';
import { PasswordPanel } from '../../../components/PasswordPanel';
import { SecondFactorPanel } from '../../../components/SecondFactorPanel';
import type { LoginState } from '../../../lib/loginState';

const PASSWORD_STEP = (
  <PasswordPanel account="USER" title="Sign into NCM" description="Use your NCM account.">
    <ButtonLink to="/password-reset" variant="secondary">
      Forgot your password?
    </ButtonLink>
    <ButtonLink to="/signup" variant="secondary">
      Sign up
    </ButtonLink>
  </PasswordPanel>
);

/**
 * For Users. It never mentions Admins (spec A2.2 AC4), and shows one the form like a guest. After
 * the login, Users get to the page that sent them here.
 */
export function LoginPage() {
  const { returnTo = { pathname: '/' } } = (useLocation().state ?? {}) as LoginState;

  return (
    <WithSession>
      {(session) => <Page title="Log in">{currentStep(session, returnTo)}</Page>}
    </WithSession>
  );
}

function currentStep({ visitor, owedStep }: SessionResponse, returnTo: Partial<Path>) {
  if (visitor !== 'USER') return PASSWORD_STEP;
  return owedStep === 'SECOND_FACTOR' ? <SecondFactorPanel /> : <Navigate to={returnTo} replace />;
}
