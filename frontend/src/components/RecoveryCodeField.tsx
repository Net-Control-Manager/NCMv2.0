import { TextField } from './TextField';

/** The `code` field of a form that asks for a recovery code. */
export function RecoveryCodeField() {
  return (
    <TextField
      name="code"
      label="Recovery code"
      hint="One of the codes you saved during setup. Each works once."
      autoComplete="off"
      autoCapitalize="characters"
      spellCheck={false}
      autoFocus
    />
  );
}
