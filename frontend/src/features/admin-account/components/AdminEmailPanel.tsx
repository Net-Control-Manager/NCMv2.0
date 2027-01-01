import { type AdminResponse, requestAdminEmailChange } from '../../../api';
import { ChangeEmailPanel, type NewEmail } from '../../../components/ChangeEmailPanel';
import { useAdminAction } from '../../../hooks/useAdminAction';

export function AdminEmailPanel({ admin: { id, email } }: { admin: AdminResponse }) {
  const requestChange = useAdminAction((body: NewEmail) =>
    requestAdminEmailChange({ path: { id }, body }),
  );

  return (
    <ChangeEmailPanel
      email={email}
      requestChange={requestChange}
      describeNextStep={(newEmail) =>
        `Check your email. A link is on its way to ${newEmail}. Your address changes when you open that link in a browser where you are logged in, within 24 hours, and confirm. We also wrote to ${email} about this.`
      }
    />
  );
}
