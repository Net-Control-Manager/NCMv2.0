import { TextField } from './TextField';

/** The `code` field of a form that asks for a code from an email. */
export function EmailCodeField() {
  return (
    <TextField
      name="code"
      label="Code from your email"
      hint="The 6 digits in our latest email to you. They work for 10 minutes."
      autoComplete="one-time-code"
      inputMode="numeric"
      autoFocus
    />
  );
}
