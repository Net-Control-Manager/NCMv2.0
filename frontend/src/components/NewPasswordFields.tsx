import { TextField } from './TextField';

/** For a form with `newPasswordSchema`. Typed twice, because a typing mistake locks someone out. */
export function NewPasswordFields() {
  return (
    <>
      <TextField
        name="newPassword"
        label="New password"
        hint="At least 12 characters."
        type="password"
        autoComplete="new-password"
        autoFocus
      />
      <TextField
        name="repeatedPassword"
        label="Repeat the new password"
        type="password"
        autoComplete="new-password"
      />
    </>
  );
}
