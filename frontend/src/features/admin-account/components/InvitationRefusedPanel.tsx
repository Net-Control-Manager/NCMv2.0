import { ButtonLink } from '../../../components/ButtonLink';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';

export function InvitationRefusedPanel() {
  return (
    <LinkRefusedPanel reason="It was already used or cancelled, is too old, or is not complete. If you already chose a password, log in to continue. Otherwise ask the Admin who invited you for a new invitation.">
      <ButtonLink to="/admin/login">Log in</ButtonLink>
    </LinkRefusedPanel>
  );
}
