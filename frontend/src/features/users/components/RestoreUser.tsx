import { restoreUser } from '../../../api';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';
import { SensitiveActionButton } from '../../../components/SensitiveActionButton';

export function RestoreUser({ user: { id, email }, onDone }: UserActionProps) {
  return (
    <SensitiveActionButton
      label="Restore account"
      title="Restore this account?"
      description={`${email} can log in again with the same password and 2FA. The Stations were released and must be claimed again.`}
      action={useUserAction(() => restoreUser({ path: { id } }))}
      onDone={() => {
        onDone(`The account ${email} is restored.`);
      }}
    />
  );
}
