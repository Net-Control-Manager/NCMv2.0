import { requestEmailChange } from '../../../api';
import { ChangeEmailPanel, type NewEmail } from '../../../components/ChangeEmailPanel';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';

/** The new address counts only after its link is opened (spec A2.2 AC15). */
export function EmailPanel({ email }: { email: string }) {
  const requestChange = useSensitiveAction((body: NewEmail) => requestEmailChange({ body }));

  return (
    <ChangeEmailPanel
      email={email}
      requestChange={requestChange}
      // The API doesn't tell whether the address has an account, so this can't either.
      describeNextStep={(newEmail) =>
        `Check your email. If ${newEmail} can be used, a link is on its way to it. Your address changes when you open that link within 24 hours and confirm. We also wrote to ${email} about this.`
      }
    />
  );
}
