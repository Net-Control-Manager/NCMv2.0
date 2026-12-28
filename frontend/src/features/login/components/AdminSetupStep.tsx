import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Panel } from '../../../components/Panel';
import { PanelError } from '../../../components/PanelError';
import { readProblem } from '../../../lib/problem';
import { useAdminSetup } from '../hooks/useAdminSetup';
import { AdminSetupForm, type AdminSetupFormProps } from './AdminSetupForm';
import { AdminSetupWithPasswordForm } from './AdminSetupWithPasswordForm';

const TITLE = 'Set up your account';

export function AdminSetupStep({ onSubmit }: Pick<AdminSetupFormProps, 'onSubmit'>) {
  const { data: setup, error, refetch } = useAdminSetup();

  if (setup?.needsNewPassword) {
    return (
      <Panel
        title={TITLE}
        description="Before you can do anything else, replace the password you were given and turn on two-factor login."
      >
        <AdminSetupWithPasswordForm setup={setup} onSubmit={onSubmit} />
      </Panel>
    );
  }
  if (setup) {
    return (
      <Panel
        title={TITLE}
        description="Before you can do anything else, enter your name and turn on two-factor login."
      >
        <AdminSetupForm setup={setup} onSubmit={onSubmit} />
      </Panel>
    );
  }
  if (error) {
    return (
      <Panel title={TITLE}>
        <PanelError>{readProblem(error)?.detail ?? 'The setup could not be loaded.'}</PanelError>
        <ButtonRow>
          <Button variant="secondary" onClick={() => void refetch()}>
            Try again
          </Button>
        </ButtonRow>
      </Panel>
    );
  }
  return (
    <Panel title={TITLE}>
      <p role="status">Loading the setup…</p>
    </Panel>
  );
}
