import { Button } from '../../../components/Button';
import { ButtonLink } from '../../../components/ButtonLink';
import { Icon } from '../../../components/Icon';
import { CallsignForm } from './CallsignForm';
import { NonHamOption } from './NonHamOption';
import { SignInOption } from './SignInOption';
import styles from './SignInOptions.module.css';

interface SignInOptionsProps {
  onBrowse: () => void;
  /** On the way to the login page. */
  onLogin: () => void;
  /** After signing in with a callsign. */
  onSignedIn: () => void;
}

/** The four choices of docs/specs/M.A2/signin-popup.png. */
export function SignInOptions({ onBrowse, onLogin, onSignedIn }: SignInOptionsProps) {
  return (
    <div className={styles.options}>
      <div className={styles.withAndWithoutAccount}>
        <SignInOption
          icon={<Icon name="idCard" size="large" />}
          title="Enter Your Callsign"
          description="Use NCM without an account"
        >
          <CallsignForm
            kind="FCC"
            label="Your callsign"
            submitLabel="Submit"
            onSignedIn={onSignedIn}
          />
        </SignInOption>
        <SignInOption
          icon={<Icon name="userLock" size="large" />}
          title="Sign Into NCM"
          description="Use your NCM Account"
        >
          <ButtonLink to="/login" onClick={onLogin}>
            Log In <span aria-hidden="true">»</span>
          </ButtonLink>
        </SignInOption>
      </div>
      <NonHamOption onSignedIn={onSignedIn} />
      <SignInOption title="Browse NCM as a Guest" description="Browse NCM with View-Only access">
        <Button onClick={onBrowse}>
          Browse NCM <span aria-hidden="true">»</span>
        </Button>
      </SignInOption>
    </div>
  );
}
