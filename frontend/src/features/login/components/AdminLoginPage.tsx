import { Navigate } from 'react-router';
import type { SessionResponse } from '../../../api';
import { Page } from '../../../components/Page';
import { WithSession } from '../../../components/WithSession';
import { AdminPasswordPanel } from './AdminPasswordPanel';
import { AdminSetupPanel } from './AdminSetupPanel';
import { SecondFactorPanel } from './SecondFactorPanel';

const NEXT_STEP = {
  SECOND_FACTOR: <SecondFactorPanel />,
  ADMIN_SETUP: <AdminSetupPanel />,
  NONE: <Navigate to="/admin/external-service-keys" replace />,
};

/** Every login step has the same address, so a reload continues where the Admin was. */
export function AdminLoginPage() {
  return (
    <WithSession>
      {(session) => <Page title="Admin login">{currentStep(session)}</Page>}
    </WithSession>
  );
}

function currentStep({ visitor, owedStep }: SessionResponse) {
  return visitor === 'ADMIN' ? NEXT_STEP[owedStep] : <AdminPasswordPanel />;
}
