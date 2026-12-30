import type { UserResponse } from '../../../api';
import { ButtonRow } from '../../../components/ButtonRow';
import { Dialog } from '../../../components/Dialog';
import { describeTwoFactor, describeUserStatus } from '../userTexts';
import { ChangeUserEmail } from './ChangeUserEmail';
import { ImpersonateUser } from './ImpersonateUser';
import { ReleaseStation } from './ReleaseStation';
import { RemoveAuthenticatorApp } from './RemoveAuthenticatorApp';
import { RestoreUser } from './RestoreUser';
import { SendResetLink } from './SendResetLink';
import { SuspendUser } from './SuspendUser';
import { UnsuspendUser } from './UnsuspendUser';

interface UserDialogProps {
  user: UserResponse;
  onDone: (message: string) => void;
  onClose: () => void;
}

/** Everything an Admin can do with a User (spec A2.7 AC4 to AC9). Closes after a change. */
export function UserDialog({ user, onDone, onClose }: UserDialogProps) {
  const isActive = !user.isSuspended && !user.isDeleted;
  const actionProps = {
    user,
    onDone: (message: string) => {
      onDone(message);
      onClose();
    },
  };

  return (
    <Dialog
      title={user.email}
      description={`Status: ${describeUserStatus(user)}. 2FA: ${describeTwoFactor(user)}.`}
      isOpen
      onClose={onClose}
    >
      <ButtonRow>
        {isActive && <SendResetLink {...actionProps} />}
        {isActive && <ChangeUserEmail {...actionProps} />}
        {isActive && user.hasAuthenticatorApp && <RemoveAuthenticatorApp {...actionProps} />}
        {user.stations.map((station) => (
          <ReleaseStation key={station.id} station={station} {...actionProps} />
        ))}
        {isActive && <ImpersonateUser user={user} />}
        {user.isSuspended ? <UnsuspendUser {...actionProps} /> : <SuspendUser {...actionProps} />}
        {user.isDeleted && <RestoreUser {...actionProps} />}
      </ButtonRow>
    </Dialog>
  );
}
