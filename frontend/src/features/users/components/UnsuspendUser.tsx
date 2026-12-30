import { unsuspendUser } from '../../../api';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';
import { SensitiveActionButton } from '../../../components/SensitiveActionButton';

export function UnsuspendUser({ user: { id, email }, onDone }: UserActionProps) {
  return (
    <SensitiveActionButton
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
