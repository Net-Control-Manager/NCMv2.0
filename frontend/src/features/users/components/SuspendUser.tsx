import { suspendUser } from '../../../api';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';
import { SensitiveActionButton } from '../../../components/SensitiveActionButton';

export function SuspendUser({ user: { id, email }, onDone }: UserActionProps) {
  return (
    <SensitiveActionButton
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
