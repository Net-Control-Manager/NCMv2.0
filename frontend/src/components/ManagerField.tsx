import { TextField } from './TextField';

/** For someone who should manage a Group. */
export function ManagerField({ name }: { name: string }) {
  return (
    <TextField
      name={name}
      label="Callsign or email address"
      autoComplete="off"
      autoCapitalize="none"
      autoCorrect="off"
      spellCheck={false}
    />
  );
}
