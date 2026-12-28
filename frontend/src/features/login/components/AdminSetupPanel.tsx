import { useQueryClient } from '@tanstack/react-query';
import { Panel } from '../../../components/Panel';
import { RecoveryCodesPanel } from '../../../components/RecoveryCodesPanel';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';
import { useCompleteAdminSetup } from '../hooks/useCompleteAdminSetup';
import { AdminSetupForm } from './AdminSetupForm';

/** A new Admin can do nothing else until this is complete (spec A2.2 AC2). */
export function AdminSetupPanel() {
  const queryClient = useQueryClient();
  const { data: recoveryCodes, mutateAsync: completeSetup } = useCompleteAdminSetup();

  if (recoveryCodes) {
    return (
      <RecoveryCodesPanel
        codes={recoveryCodes.codes}
        onSaved={() => void queryClient.invalidateQueries({ queryKey: SESSION_QUERY_KEY })}
      />
    );
  }
  return (
    <Panel
      title="Set up your account"
      description="Before you can do anything else, replace the password you were given and turn on two-factor login."
    >
      <AdminSetupForm onSubmit={completeSetup} />
    </Panel>
  );
}
