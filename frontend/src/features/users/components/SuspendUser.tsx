import { suspendUser } from '../../../api';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';
import { UserActionButton } from './UserActionButton';

export function SuspendUser({ user: { id, email }, onDone }: UserActionProps) {
  return (
    <UserActionButton
      label="Suspend"
      title="Suspend this User?"
      description={`${email} is logged out at once and can't log in until you end the suspension.`}
      action={useUserAction(() => suspendUser({ path: { id } }))}
      onDone={() => {
        onDone(`${email} is suspended.`);
      }}
    />
  );
}
