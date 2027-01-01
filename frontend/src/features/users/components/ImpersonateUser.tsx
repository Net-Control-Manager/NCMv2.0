import { startImpersonation } from '../../../api';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';
import { loadPage } from '../../../lib/loadPage';
import type { UserActionProps } from '../userActionProps';
import { SensitiveActionButton } from '../../../components/SensitiveActionButton';

/** Afterwards the public site opens as this User (spec A2.7 AC9). */
export function ImpersonateUser({ user: { id, email } }: Pick<UserActionProps, 'user'>) {
  return (
    <SensitiveActionButton
      label="Act as this User"
      title="Act as this User?"
      description={`You use NCM as ${email} for 30 minutes at most. We tell the User by email, and record what you change. You can't change how the User logs in.`}
      action={useSensitiveAction(() => startImpersonation({ path: { id } }))}
      onDone={() => {
        loadPage('/');
      }}
    />
  );
}
