import { unsuspendUser } from '../../../api';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';
import { UserActionButton } from './UserActionButton';

export function UnsuspendUser({ user: { id, email }, onDone }: UserActionProps) {
  return (
    <UserActionButton
      label="End suspension"
      title="End the suspension?"
      description={`${email} can log in again.`}
      action={useUserAction(() => unsuspendUser({ path: { id } }))}
      onDone={() => {
        onDone(`${email} is no longer suspended.`);
      }}
    />
  );
}
