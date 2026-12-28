import { QRCodeSVG } from 'qrcode.react';
import type { TotpSetupResponse } from '../api';
import styles from './AuthenticatorAppKey.module.css';

const GROUPS_OF_FOUR = /.{1,4}/g;

/** The standard's empty border. Scanners need it, most of all on a dark page. */
const QUIET_ZONE = 4;

export function AuthenticatorAppKey({ secret, setupUri }: TotpSetupResponse) {
  return (
    <div className={styles.setup}>
      <p className={styles.explanation}>
        Scan this QR code with an authenticator app, such as Google Authenticator or 1Password.
      </p>
      <QRCodeSVG
        value={setupUri}
        title="QR code for your authenticator app"
        marginSize={QUIET_ZONE}
        className={styles.qrCode}
      />
      <p className={styles.explanation}>Can&apos;t scan it? Enter this key in the app:</p>
      <code className={styles.secret}>{secret.match(GROUPS_OF_FOUR)?.join(' ')}</code>
    </div>
  );
}
