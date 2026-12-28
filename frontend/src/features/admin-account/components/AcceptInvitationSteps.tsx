import { Navigate } from 'react-router';
import { readProblem } from '../../../lib/problem';
import { useAcceptInvitation } from '../hooks/useAcceptInvitation';
import { ChoosePasswordPanel } from './ChoosePasswordPanel';
import { InvitationRefusedPanel } from './InvitationRefusedPanel';

/**
 * Only sending the form uses up the link, not opening it: some mail programs open every link. The
 * Admin login page then shows the rest of the setup.
 */
export function AcceptInvitationSteps({ token }: { token: string }) {
  const { mutateAsync: acceptInvitation, isSuccess, error } = useAcceptInvitation();

  if (isSuccess) return <Navigate to="/admin/login" replace />;
  if (readProblem(error)?.code === 'LINK_INVALID') return <InvitationRefusedPanel />;
  return <ChoosePasswordPanel onSubmit={(password) => acceptInvitation({ token, password })} />;
}
