import { QRCodeSVG } from 'qrcode.react';
import { type TotpAccount, useTotpSetup } from '../hooks/useTotpSetup';
import { readProblem } from '../lib/problem';
import { Button } from './Button';
import { ErrorMessage } from './ErrorMessage';
import styles from './AuthenticatorAppSetup.module.css';

const GROUPS_OF_FOUR = /.{1,4}/g;

/** The standard's empty border. Scanners need it, most of all on a dark page. */
const QUIET_ZONE = 4;

export function AuthenticatorAppSetup({ account }: { account: TotpAccount }) {
  const { data: totpSetup, error, refetch } = useTotpSetup(account);

  if (totpSetup) {
    return (
      <div className={styles.setup}>
        <p className={styles.explanation}>
          Scan this QR code with an authenticator app, such as Google Authenticator or 1Password.
        </p>
        <QRCodeSVG
          value={totpSetup.setupUri}
          title="QR code for your authenticator app"
          marginSize={QUIET_ZONE}
          className={styles.qrCode}
        />
        <p className={styles.explanation}>Can&apos;t scan it? Enter this key in the app:</p>
        <code className={styles.secret}>{totpSetup.secret.match(GROUPS_OF_FOUR)?.join(' ')}</code>
      </div>
    );
  }
  if (error) {
    return (
      <div className={styles.setup}>
        <ErrorMessage>
          {readProblem(error)?.detail ?? 'The QR code could not be loaded.'}
        </ErrorMessage>
        <Button variant="secondary" onClick={() => void refetch()}>
          Try again
        </Button>
      </div>
    );
  }
  return <p role="status">Loading the QR code…</p>;
}
