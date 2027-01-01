import { useRef, useState } from 'react';
import type { GroupInvitationResponse } from '../../../api';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { SectionBox } from '../../../components/SectionBox';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { useAnswerInvitation } from '../hooks/useAnswerInvitation';
import { useGroupInvitations } from '../hooks/useGroupInvitations';
import { DeclineInvitationDialog } from './DeclineInvitationDialog';
import { GroupInvitationItem } from './GroupInvitationItem';
import styles from './GroupInvitations.module.css';

interface GroupInvitationsProps {
  /** When the User accepts or declines one. */
  onAnswer: () => void;
}

/** Shown only while there are invitations, or something to say about the last one. */
export function GroupInvitations({ onAnswer }: GroupInvitationsProps) {
  const { data: invitations = [], error: loadingError } = useGroupInvitations();
  const { mutate, variables, isPending, isSuccess, error } = useAnswerInvitation();
  const [declined, setDeclined] = useState<GroupInvitationResponse>();
  const outcomeRef = useRef<HTMLDivElement>(null);

  function sendAnswer(invitation: GroupInvitationResponse, isAccepted: boolean) {
    onAnswer();
    // The button that had the focus is gone with its invitation.
    const focusOutcome = () => outcomeRef.current?.focus();
    mutate({ invitation, isAccepted }, { onSettled: focusOutcome });
  }

  return (
    <>
      <ActionOutcome ref={outcomeRef} error={error}>
        {isSuccess &&
          (variables.isAccepted
            ? `You now manage ${variables.invitation.groupName}.`
            : `You declined the invitation to manage ${variables.invitation.groupName}.`)}
      </ActionOutcome>
      {loadingError && <ProblemMessage error={loadingError} />}
      {invitations.length > 0 && (
        <SectionBox title="Invitations">
          <ul className={styles.invitations}>
            {invitations.map((invitation) => (
              <GroupInvitationItem
                key={invitation.id}
                invitation={invitation}
                isBusy={isPending}
                onAccept={() => {
                  sendAnswer(invitation, true);
                }}
                onDecline={() => {
                  setDeclined(invitation);
                }}
              />
            ))}
          </ul>
        </SectionBox>
      )}
      <DeclineInvitationDialog
        invitation={declined}
        onClose={() => {
          setDeclined(undefined);
        }}
        onConfirm={(invitation) => {
          setDeclined(undefined);
          sendAnswer(invitation, false);
        }}
      />
    </>
  );
}
