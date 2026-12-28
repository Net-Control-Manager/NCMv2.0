import { TextField } from '../../../components/TextField';

/** The `code` field of a form that asks for a code from an authenticator app. */
export function TotpCodeField({ autoFocus }: { autoFocus?: boolean }) {
  return (
    <TextField
      name="code"
      label="Code from your app"
      hint="The 6 digits that your authenticator app shows for NCM."
      autoComplete="one-time-code"
      inputMode="numeric"
      autoFocus={autoFocus}
    />
  );
}
