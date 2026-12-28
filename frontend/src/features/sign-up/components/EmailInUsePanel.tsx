import { ButtonLink } from '../../../components/ButtonLink';
import { LinkRefusedPanel } from '../../../components/LinkRefusedPanel';

/** Only the owner of the address gets here, with a second sign-up link (spec A2.2 §6, T12). */
export function EmailInUsePanel() {
  return (
    <LinkRefusedPanel
      title="You already have an account"
      reason="This email address was already used to sign up. Nothing has changed."
    >
      <ButtonLink to="/login">Log in</ButtonLink>
      <ButtonLink to="/password-reset" variant="secondary">
        Forgot your password?
      </ButtonLink>
    </LinkRefusedPanel>
  );
}
