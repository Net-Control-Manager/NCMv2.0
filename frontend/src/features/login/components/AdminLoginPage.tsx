import { Navigate } from 'react-router';
import type { SessionResponse } from '../../../api';
import { ButtonLink } from '../../../components/ButtonLink';
import { Page } from '../../../components/Page';
import { WithSession } from '../../../components/WithSession';
import { AdminSetupPanel } from './AdminSetupPanel';
import { PasswordPanel } from '../../../components/PasswordPanel';
import { SecondFactorPanel } from '../../../components/SecondFactorPanel';

const NEXT_STEP = {
  SECOND_FACTOR: <SecondFactorPanel />,
  ADMIN_SETUP: <AdminSetupPanel />,
  NONE: <Navigate to="/admin/external-service-keys" replace />,
};

const PASSWORD_STEP = (
  <PasswordPanel account="ADMIN" title="Log in" description="For administrators of NCM only.">
    <ButtonLink to="/admin/password-reset" variant="secondary">
      Forgot your password?
    </ButtonLink>
  </PasswordPanel>
);

/** Every login step has the same address, so a reload continues where the Admin was. */
export function AdminLoginPage() {
  return (
    <WithSession>
      {(session) => <Page title="Admin login">{currentStep(session)}</Page>}
    </WithSession>
  );
}

function currentStep({ visitor, owedStep }: SessionResponse) {
  return visitor === 'ADMIN' ? NEXT_STEP[owedStep] : PASSWORD_STEP;
}
