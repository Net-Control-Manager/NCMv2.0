import { sendUserPasswordResetLink } from '../../../api';
import { useUserAction } from '../hooks/useUserAction';
import type { UserActionProps } from '../userActionProps';
import { UserActionButton } from './UserActionButton';

export function SendResetLink({ user: { id, email }, onDone }: UserActionProps) {
  return (
    <UserActionButton
      label="Send reset link"
      title="Send a password reset link?"
      description={`${email} gets an email with a link to choose a new password. You never see the link.`}
      action={useUserAction(() => sendUserPasswordResetLink({ path: { id } }))}
      onDone={() => {
        onDone(`A password reset link is on its way to ${email}.`);
      }}
    />
  );
}
