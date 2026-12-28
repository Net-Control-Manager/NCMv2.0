import { TextField } from './TextField';

/** The `email` field of a form that asks for the address of an account. */
export function EmailField() {
  return (
    <TextField name="email" label="Email address" type="email" autoComplete="username" autoFocus />
  );
}
