import { TextField } from './TextField';

/** The `password` field of a form that asks for the password of an existing account. */
export function CurrentPasswordField({ autoFocus }: { autoFocus?: boolean }) {
  return (
    <TextField
      name="password"
      label="Password"
      type="password"
      autoComplete="current-password"
      autoFocus={autoFocus}
    />
  );
}
