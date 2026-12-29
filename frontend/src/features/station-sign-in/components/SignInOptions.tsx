import { Button } from '../../../components/Button';
import { ButtonLink } from '../../../components/ButtonLink';
import { CallsignForm } from './CallsignForm';
import { NonHamOption } from './NonHamOption';
import { OptionIcon } from './OptionIcon';
import { SignInOption } from './SignInOption';
import styles from './SignInOptions.module.css';

interface SignInOptionsProps {
  onBrowse: () => void;
  /** After signing in with a callsign, or on the way to the login page. */
  onLeave: () => void;
}

/** The four choices of docs/specs/M.A2/signin-popup.png. */
export function SignInOptions({ onBrowse, onLeave }: SignInOptionsProps) {
  return (
    <div className={styles.options}>
      <div className={styles.withAndWithoutAccount}>
        <SignInOption
          icon={<OptionIcon shape="card" />}
          title="Enter Your Callsign"
          description="Use NCM without an account"
        >
          <CallsignForm
            kind="FCC"
            label="Your callsign"
            submitLabel="Submit"
            onSignedIn={onLeave}
          />
        </SignInOption>
        <SignInOption
          icon={<OptionIcon shape="account" />}
          title="Sign Into NCM"
          description="Use your NCM Account"
        >
          <ButtonLink to="/login" onClick={onLeave}>
            Log In <span aria-hidden="true">»</span>
          </ButtonLink>
        </SignInOption>
      </div>
      <NonHamOption onSignedIn={onLeave} />
      <SignInOption title="Browse NCM as a Guest" description="Browse NCM with View-Only access">
        <Button onClick={onBrowse}>
          Browse NCM <span aria-hidden="true">»</span>
        </Button>
      </SignInOption>
    </div>
  );
}
