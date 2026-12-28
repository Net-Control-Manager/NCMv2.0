import { AuthenticatorAppKey } from '../../../components/AuthenticatorAppKey';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { PanelError } from '../../../components/PanelError';
import { readProblem } from '../../../lib/problem';
import { useTotpSetup } from '../hooks/useTotpSetup';

export function AuthenticatorAppSetup() {
  const { data: totpSetup, error, refetch } = useTotpSetup();

  if (totpSetup) return <AuthenticatorAppKey {...totpSetup} />;
  if (error) {
    return (
      <div>
        <PanelError>{readProblem(error)?.detail ?? 'The QR code could not be loaded.'}</PanelError>
        <ButtonRow>
          <Button variant="secondary" onClick={() => void refetch()}>
            Try again
          </Button>
        </ButtonRow>
      </div>
    );
  }
  return <p role="status">Loading the QR code…</p>;
}
