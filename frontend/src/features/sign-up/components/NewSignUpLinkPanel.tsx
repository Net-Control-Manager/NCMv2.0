import { ButtonLink } from '../../../components/ButtonLink';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';

export function NewSignUpLinkPanel() {
  return (
    <LinkRefusedPanel>
      <ButtonLink to="/signup">Get a new link</ButtonLink>
      <ButtonLink to="/login" variant="secondary">
        I already have an account
      </ButtonLink>
    </LinkRefusedPanel>
  );
}
