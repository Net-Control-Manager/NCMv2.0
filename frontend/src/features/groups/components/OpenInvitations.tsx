import { useRef, useState } from 'react';
import { type ManagerInvitationResponse, withdrawManagerInvitation } from '../../../api';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { Button } from '../../../components/Button';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { DateTime } from '../../../components/DateTime';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { useManagerInvitations } from '../hooks/useManagerInvitations';
import { RowList } from './RowList';
import { RowListItem } from './RowListItem';

/** The invitations by email that nobody has accepted yet (spec A3.3 AC4). */
export function OpenInvitations({ groupId }: { groupId: string }) {
  const { data: invitations, error: loadingError } = useManagerInvitations(groupId);
  const { mutate, data, error, isPending } = useGroupChange(
    async ({ id: invitationId, email }: ManagerInvitationResponse) => {
      await withdrawManagerInvitation({ path: { groupId, invitationId } });
      return `The invitation to ${email} is withdrawn.`;
    },
  );
  const [asked, setAsked] = useState<ManagerInvitationResponse>();
  const outcomeRef = useRef<HTMLDivElement>(null);

  function closeQuestion() {
    setAsked(undefined);
  }

  return (
    <>
      <ActionOutcome ref={outcomeRef} error={error}>
        {data}
      </ActionOutcome>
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
                    setAsked(invitation);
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
        isOpen={!!asked}
        onClose={closeQuestion}
        onConfirm={() => {
          closeQuestion();
          // The button that had the focus is gone with its row.
          if (asked) mutate(asked, { onSettled: () => outcomeRef.current?.focus() });
        }}
      />
    </>
  );
}
