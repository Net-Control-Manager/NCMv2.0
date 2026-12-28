import { ButtonLink } from '../../../components/ButtonLink';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';

/** A refused link doesn't tell whose it was, so this offers both kinds of account. */
export function NewResetLinkPanel() {
  return (
    <LinkRefusedPanel>
      <ButtonLink to="/password-reset">Get a new link</ButtonLink>
      <ButtonLink to="/admin/password-reset" variant="secondary">
        Get a new link for an Admin account
      </ButtonLink>
    </LinkRefusedPanel>
  );
}
