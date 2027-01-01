import type { ManagerInvitationResponse } from '../../../api';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { Button } from '../../../components/Button';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { DateTime } from '../../../components/DateTime';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useAskedRemoval } from '../hooks/useAskedRemoval';
import { useManagerInvitations } from '../hooks/useManagerInvitations';
import { RowList } from './RowList';
import { RowListItem } from './RowListItem';

/** The invitations by email that nobody has accepted yet (spec A3.3 AC4). */
export function OpenInvitations({ groupId }: { groupId: string }) {
  const { endpoints } = useGroupAccess();
  const { data: invitations, error: loadingError } = useManagerInvitations(groupId);
  const { asked, ask, isPending, outcome, question } = useAskedRemoval(
    async ({ id: invitationId, email }: ManagerInvitationResponse) => {
      await endpoints.withdrawInvitation({ path: { groupId, invitationId } });
      return `The invitation to ${email} is withdrawn.`;
    },
  );

  return (
    <>
      <ActionOutcome {...outcome} />
      {!invitations && (loadingError ? <ProblemMessage error={loadingError} /> : <p>Loading…</p>)}
      {invitations?.length === 0 && <p>There are no open invitations.</p>}
      {!!invitations?.length && (
        <RowList label="Open invitations">
          {invitations.map((invitation) => (
            <RowListItem
              key={invitation.id}
              actions={
                <Button
                  variant="secondary"
                  isBusy={isPending}
                  aria-label={`Withdraw the invitation to ${invitation.email}`}
                  onClick={() => {
                    ask(invitation);
                  }}
                >
                  Withdraw
                </Button>
              }
            >
              <strong>{invitation.email}</strong> · ends on{' '}
              <DateTime value={invitation.expiresAt} />
            </RowListItem>
          ))}
        </RowList>
      )}
      <ConfirmDialog
        title="Withdraw this invitation?"
        description={`${asked?.email ?? ''} can't accept it any more. You can invite the address again later.`}
        confirmLabel="Withdraw invitation"
        {...question}
      />
    </>
  );
}
