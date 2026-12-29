import { TextField } from './TextField';

interface CallsignFieldProps {
  label: string;
  /** Shows only a placeholder, where a heading beside the field already says what it is for. */
  isLabelHidden?: boolean;
}

/** The `callsign` field of a form. */
export function CallsignField({ label, isLabelHidden }: CallsignFieldProps) {
  return (
    <TextField
      name="callsign"
      label={label}
      isLabelHidden={isLabelHidden}
      isCentered={isLabelHidden}
      placeholder={isLabelHidden ? 'CALLSIGN' : undefined}
      isInCapitals
      autoComplete="off"
      autoCorrect="off"
      spellCheck={false}
    />
  );
}
