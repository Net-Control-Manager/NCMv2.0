import type { GroupInvitationResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { DateTime } from '../../../components/DateTime';
import styles from './GroupInvitationItem.module.css';

interface GroupInvitationItemProps {
  invitation: GroupInvitationResponse;
  isBusy: boolean;
  onAccept: () => void;
  onDecline: () => void;
}

export function GroupInvitationItem({
  invitation: { groupName, groupCallsign, expiresAt },
  isBusy,
  onAccept,
  onDecline,
}: GroupInvitationItemProps) {
  return (
    <li className={styles.item}>
      <div className={styles.text}>
        <p className={styles.line}>
          You are invited to manage <strong>{groupName}</strong> ({groupCallsign}).
        </p>
        <p className={[styles.line, styles.end].join(' ')}>
          The invitation ends on <DateTime value={expiresAt} />.
        </p>
      </div>
      <ButtonRow>
        <Button isBusy={isBusy} aria-label={`Accept: ${groupName}`} onClick={onAccept}>
          Accept
        </Button>
        <Button
          variant="secondary"
          isBusy={isBusy}
          aria-label={`Decline: ${groupName}`}
          onClick={onDecline}
        >
          Decline
        </Button>
      </ButtonRow>
    </li>
  );
}
