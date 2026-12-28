import { useQueryClient } from '@tanstack/react-query';
import { RecoveryCodesPanel } from '../../../components/RecoveryCodesPanel';
import { SESSION_QUERY_KEY } from '../../../hooks/useSession';
import { useCompleteAdminSetup } from '../hooks/useCompleteAdminSetup';
import { AdminSetupStep } from './AdminSetupStep';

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
  return <AdminSetupStep onSubmit={completeSetup} />;
}
